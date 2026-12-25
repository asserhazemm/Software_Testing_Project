package ui;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Section C - UI tests for the Client Dashboard (pages/dashboard.html).
 *
 * <p>Oracle: edited GUI specification (Fall 2026), Page 2 and section 4 (transfer rules).
 * Tests with IDs in the "bugs/" screenshots are expected to fail until the corresponding UI
 * bug (UI-B03 / UI-B04) is fixed.</p>
 */
@Tag("ui")
class DashboardUiTest extends UiTestBase {

    private static final String MSG_EMPTY_AMOUNT = "Please enter an amount.";
    private static final String MSG_NOT_A_NUMBER = "Amount must be a valid number.";
    private static final String MSG_NOT_POSITIVE = "Amount must be greater than $0.00.";
    private static final String MSG_TRANSFER_FAILED =
            "Transfer failed: Check status, balance, or transfer limit ($1,000.00)";
    private static final String MSG_WITHDRAW_FAILED =
            "Withdrawal failed: Insufficient funds, suspended/closed account, or invalid amount.";

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    @SuppressWarnings("unchecked")
    private static List<Object> api(String expression) {
        Object raw = js("var r = " + expression + "; return [r.ok, r.message];");
        return (List<Object>) raw;
    }

    private static boolean ok(List<Object> result) {
        return Boolean.TRUE.equals(result.get(0));
    }

    private static String message(List<Object> result) {
        return String.valueOf(result.get(1));
    }

    private static double storedBalance(String accountNumber) {
        Object value = js("return window.BankApp.findAccount(window.BankApp.loadState(), arguments[0]).balance;",
                accountNumber);
        return ((Number) value).doubleValue();
    }

    private static String storedStatus(String accountNumber) {
        return String.valueOf(js("return window.BankApp.findAccount(window.BankApp.loadState(), arguments[0]).status;",
                accountNumber));
    }

    private static long storedTransactionCount() {
        Object value = js("return window.BankApp.loadState().transactions.length;");
        return ((Number) value).longValue();
    }

    private static String dailyUsage() {
        return text("dailyTransferUsage");
    }

    private static String firstActivityRowText() {
        return driver.findElement(By.cssSelector("#txHistoryBody tr")).getText();
    }

    private static void assertNotification(String expectedMessage, String expectedClass) {
        WebElement box = el("notificationBox");
        assertTrue(box.isDisplayed(), "Notification box must be visible");
        assertEquals(expectedMessage, box.getText().trim(), "Notification message");
        assertTrue(hasClass(box, expectedClass),
                "Notification should have class '" + expectedClass + "', classes were: " + classesOf(box));
    }

    // ------------------------------------------------------------------
    // State-dependent summary, colours and button states (UI-D-01 to UI-D-07)
    // ------------------------------------------------------------------

    @Test
    @DisplayName("UI-D-01: Verified account summary is shown, badge is green, and all three buttons are enabled")
    void uiD01_verifiedSummaryButtonsAndColours() {
        openDashboard(ACC_VERIFIED);

        assertEquals("Hamzah Elleithy", text("ownerName"));
        assertEquals(ACC_VERIFIED, text("accountNumber"));
        assertEquals("$2,500.00", text("accountBalance"));

        WebElement badge = el("accountStatus");
        assertEquals("Verified", badge.getText().trim());
        assertTrue(hasClass(badge, "status-verified"), "Verified badge class");
        assertEquals(GREEN, cssColor("accountStatus"), "Verified badge must be green");

        assertTrue(el("depositBtn").isEnabled() && !isDisabled("depositBtn"), "Deposit enabled");
        assertTrue(el("withdrawBtn").isEnabled() && !isDisabled("withdrawBtn"), "Withdraw enabled");
        assertTrue(el("transferBtn").isEnabled() && !isDisabled("transferBtn"), "Transfer enabled");
        assertEquals("Deposit", text("depositBtn"));
        assertEquals("Withdraw", text("withdrawBtn"));
        assertEquals("Transfer", text("transferBtn"));
        assertNotNull(el("amountInput"));
        assertNotNull(el("targetAccountInput"));
    }

    @Test
    @DisplayName("UI-D-02: Suspended account shows orange badge; Deposit enabled, Withdraw and Transfer disabled")
    void uiD02_suspendedSummaryAndLockedButtons() {
        openDashboard(ACC_SUSPENDED);

        assertEquals("Sara Mansour", text("ownerName"));
        assertEquals(ACC_SUSPENDED, text("accountNumber"));
        assertEquals("$850.00", text("accountBalance"));

        WebElement badge = el("accountStatus");
        assertEquals("Suspended", badge.getText().trim());
        assertTrue(hasClass(badge, "status-suspended"), "Suspended badge class");
        assertEquals(ORANGE, cssColor("accountStatus"), "Suspended badge must be orange");

        assertTrue(el("depositBtn").isEnabled() && !isDisabled("depositBtn"), "Deposit stays enabled");
        assertTrue(isDisabled("withdrawBtn") && !el("withdrawBtn").isEnabled(), "Withdraw disabled");
        assertTrue(isDisabled("transferBtn") && !el("transferBtn").isEnabled(), "Transfer disabled");
        capture("passes/UI-D-02_suspended_dashboard");
    }

    @Test
    @DisplayName("UI-D-03: Closed account shows red badge and all transaction buttons are disabled")
    void uiD03_closedSummaryAndAllButtonsDisabled() {
        openDashboard(ACC_CLOSED);

        assertEquals("Omar Hassan", text("ownerName"));
        assertEquals(ACC_CLOSED, text("accountNumber"));
        assertEquals("$0.00", text("accountBalance"));

        WebElement badge = el("accountStatus");
        assertEquals("Closed", badge.getText().trim());
        assertTrue(hasClass(badge, "status-closed"), "Closed badge class");
        assertEquals(RED, cssColor("accountStatus"), "Closed badge must be red");

        assertTrue(isDisabled("depositBtn") && !el("depositBtn").isEnabled(), "Deposit disabled");
        assertTrue(isDisabled("withdrawBtn") && !el("withdrawBtn").isEnabled(), "Withdraw disabled");
        assertTrue(isDisabled("transferBtn") && !el("transferBtn").isEnabled(), "Transfer disabled");
        capture("passes/UI-D-03_closed_dashboard");
    }

    @Test
    @DisplayName("UI-D-04: Unverified account has grey badge and all transaction buttons disabled (observed/team decision)")
    void uiD04_unverifiedSummaryAndButtonsDisabled() {
        openDashboard(ACC_UNVERIFIED);

        assertEquals("Lina Farouk", text("ownerName"));
        assertEquals(ACC_UNVERIFIED, text("accountNumber"));
        assertEquals("$0.00", text("accountBalance"));

        WebElement badge = el("accountStatus");
        assertEquals("Unverified", badge.getText().trim());
        assertTrue(hasClass(badge, "status-unverified"), "Unverified badge class");
        assertEquals(GREY, cssColor("accountStatus"), "Unverified badge is grey (colour not specified)");

        assertTrue(isDisabled("depositBtn"), "Unverified cannot deposit");
        assertTrue(isDisabled("withdrawBtn"), "Unverified cannot withdraw");
        assertTrue(isDisabled("transferBtn"), "Unverified cannot transfer (derived)");
        capture("passes/UI-D-04_unverified_dashboard");
    }

    @Test
    @DisplayName("UI-D-05: Suspended account - automated Withdraw and Transfer invocations fail and balances stay unchanged")
    void uiD05_suspendedAutomatedInvocationFails() {
        openDashboard(ACC_SUSPENDED);

        List<Object> withdrawal = api("window.BankApp.processWithdrawal('ACC-1002', 50)");
        assertFalse(ok(withdrawal), "Automated withdrawal must fail for a Suspended account");
        assertEquals(MSG_WITHDRAW_FAILED, message(withdrawal));
        assertEquals(850.0, storedBalance(ACC_SUSPENDED), 0.001, "Suspended balance unchanged after withdrawal attempt");

        List<Object> transfer = api("window.BankApp.processTransfer('ACC-1002', 'ACC-1001', 50)");
        assertFalse(ok(transfer), "Automated transfer must fail for a Suspended account");
        assertEquals(MSG_TRANSFER_FAILED, normalizeMessage(message(transfer)));
        assertEquals(850.0, storedBalance(ACC_SUSPENDED), 0.001, "Suspended balance unchanged after transfer attempt");
        assertEquals(2500.0, storedBalance(ACC_VERIFIED), 0.001, "Target balance unchanged");
        assertEquals("Suspended", storedStatus(ACC_SUSPENDED));
    }

    @Test
    @DisplayName("UI-D-06: Closed account - automated Deposit, Withdraw and Transfer invocations all fail")
    void uiD06_closedAutomatedInvocationsFail() {
        openDashboard(ACC_CLOSED);

        List<Object> deposit = api("window.BankApp.processDeposit('ACC-1003', 50)");
        assertFalse(ok(deposit), "Deposit must fail for a Closed account");
        assertEquals("Deposit failed: Invalid amount or account closed.", message(deposit));

        List<Object> withdrawal = api("window.BankApp.processWithdrawal('ACC-1003', 50)");
        assertFalse(ok(withdrawal), "Withdrawal must fail for a Closed account");

        List<Object> transfer = api("window.BankApp.processTransfer('ACC-1003', 'ACC-1001', 50)");
        assertFalse(ok(transfer), "Transfer must fail for a Closed account");
        assertEquals(MSG_TRANSFER_FAILED, normalizeMessage(message(transfer)));

        assertEquals(0.0, storedBalance(ACC_CLOSED), 0.001, "Closed balance unchanged");
        assertEquals(2500.0, storedBalance(ACC_VERIFIED), 0.001, "Target balance unchanged");
        assertEquals("Closed", storedStatus(ACC_CLOSED));
    }

    @Test
    @DisplayName("UI-D-07: Unverified account - automated Deposit, Withdraw and Transfer invocations all fail")
    void uiD07_unverifiedAutomatedInvocationsFail() {
        openDashboard(ACC_UNVERIFIED);

        assertFalse(ok(api("window.BankApp.processDeposit('ACC-1004', 50)")), "Unverified cannot deposit");
        assertFalse(ok(api("window.BankApp.processWithdrawal('ACC-1004', 50)")), "Unverified cannot withdraw");
        assertFalse(ok(api("window.BankApp.processTransfer('ACC-1004', 'ACC-1001', 50)")),
                "Unverified cannot transfer (derived)");

        assertEquals(0.0, storedBalance(ACC_UNVERIFIED), 0.001, "Unverified balance unchanged");
        assertEquals(2500.0, storedBalance(ACC_VERIFIED), 0.001, "Target balance unchanged");
        assertEquals("Unverified", storedStatus(ACC_UNVERIFIED));
    }

    // ------------------------------------------------------------------
    // Amount input validation (UI-D-08 to UI-D-14)
    // ------------------------------------------------------------------

    @Test
    @DisplayName("UI-D-08: Empty amount shows the inline 'Please enter an amount.' error and blocks submission")
    void uiD08_emptyAmountShowsInlineError() {
        openDashboard(ACC_VERIFIED);
        click("depositBtn");

        assertEquals(MSG_EMPTY_AMOUNT, text("amountError"), "Inline amount error");
        assertTrue(hasClass(el("amountInput"), "invalid"), "Amount input marked invalid");
        assertNotification(MSG_EMPTY_AMOUNT, "alert-error");
        assertEquals("$2,500.00", text("accountBalance"));
        assertEquals(1L, storedTransactionCount(), "No transaction may be recorded");
    }

    @Test
    @DisplayName("UI-D-09: Non-numeric amount shows the inline 'Amount must be a valid number.' error")
    void uiD09_nonNumericAmountShowsInlineError() {
        openDashboard(ACC_VERIFIED);
        deposit("abc");

        assertEquals(MSG_NOT_A_NUMBER, text("amountError"), "Inline amount error");
        assertTrue(hasClass(el("amountInput"), "invalid"), "Amount input marked invalid");
        assertNotification(MSG_NOT_A_NUMBER, "alert-error");
        assertEquals("$2,500.00", text("accountBalance"));
        assertEquals(1L, storedTransactionCount());
    }

    @Test
    @DisplayName("UI-D-10: Zero amount shows the inline 'Amount must be greater than $0.00.' error")
    void uiD10_zeroAmountShowsInlineError() {
        openDashboard(ACC_VERIFIED);
        deposit("0");

        assertEquals(MSG_NOT_POSITIVE, text("amountError"), "Inline amount error");
        assertTrue(hasClass(el("amountInput"), "invalid"), "Amount input marked invalid");
        assertNotification(MSG_NOT_POSITIVE, "alert-error");
        assertEquals("$2,500.00", text("accountBalance"));
        assertEquals(1L, storedTransactionCount());
    }

    @Test
    @DisplayName("UI-D-11: Negative amount shows the inline 'Amount must be greater than $0.00.' error")
    void uiD11_negativeAmountShowsInlineError() {
        openDashboard(ACC_VERIFIED);
        withdraw("-50");

        assertEquals(MSG_NOT_POSITIVE, text("amountError"), "Inline amount error");
        assertTrue(hasClass(el("amountInput"), "invalid"), "Amount input marked invalid");
        assertNotification(MSG_NOT_POSITIVE, "alert-error");
        assertEquals("$2,500.00", text("accountBalance"));
        assertEquals(1L, storedTransactionCount());
    }

    @Test
    @DisplayName("UI-D-12 [UI-B03]: Sub-cent amount 0.001 must be rejected as $0.00, not accepted")
    void uiD12_subCentAmountIsRejectedAsZero() {
        openDashboard(ACC_VERIFIED);
        deposit("0.001");
        type("amountInput", "0.001"); // keep the offending input visible in the evidence screenshot
        capture("bugs/UI-B03_subcent_deposit_accepted");

        assertEquals(MSG_NOT_POSITIVE, text("amountError"),
                "0.001 rounds to $0.00, so it must be rejected as a zero amount");
        assertEquals("$2,500.00", text("accountBalance"), "Balance must not change for a $0.00 deposit");
        assertEquals(1L, storedTransactionCount(), "No $0.00 transaction may be recorded");
    }

    @Test
    @DisplayName("UI-D-13 [UI-B04]: Hex literal 0x64 contains non-numeric characters and must be rejected")
    void uiD13_hexLiteralAmountIsRejected() {
        openDashboard(ACC_VERIFIED);
        deposit("0x64");
        type("amountInput", "0x64"); // keep the offending input visible in the evidence screenshot
        capture("bugs/UI-B04_hex_amount_accepted");

        assertEquals(MSG_NOT_A_NUMBER, text("amountError"), "'0x64' must not be accepted as an amount");
        assertEquals("$2,500.00", text("accountBalance"), "Balance must not change for a rejected input");
    }

    @Test
    @DisplayName("UI-D-14 [UI-B04]: Scientific notation 1e2 contains non-numeric characters and must be rejected")
    void uiD14_scientificNotationAmountIsRejected() {
        openDashboard(ACC_VERIFIED);
        deposit("1e2");
        type("amountInput", "1e2"); // keep the offending input visible in the evidence screenshot
        capture("bugs/UI-B04_scientific_amount_accepted");

        assertEquals(MSG_NOT_A_NUMBER, text("amountError"), "'1e2' must not be accepted as an amount");
        assertEquals("$2,500.00", text("accountBalance"), "Balance must not change for a rejected input");
    }

    // ------------------------------------------------------------------
    // Deposit and Withdraw behaviour (UI-D-15 to UI-D-20)
    // ------------------------------------------------------------------

    @Test
    @DisplayName("UI-D-15: Valid deposit updates the balance, shows a success notification and persists after reload")
    void uiD15_validDepositUpdatesBalanceAndPersists() {
        openDashboard(ACC_VERIFIED);
        deposit("150.00");

        assertNotification("Deposit successful: $150.00 added to ACC-1001.", "alert-success");
        assertEquals("$2,650.00", text("accountBalance"));
        assertEquals("", fieldValue("amountInput"), "Amount input cleared after success");
        assertEquals("", text("amountError"), "No inline error after success");
        String row = firstActivityRowText();
        assertTrue(row.contains("Deposit"), "Recent activity type: " + row);
        assertTrue(row.contains("$150.00"), "Recent activity amount: " + row);
        assertTrue(row.contains("Client deposit"), "Recent activity detail: " + row);

        reload();
        assertEquals("$2,650.00", text("accountBalance"), "Balance persists after reload");
        assertTrue(firstActivityRowText().contains("$150.00"), "Transaction persists after reload");
    }

    @Test
    @DisplayName("UI-D-16: Minimum positive deposit ($0.01) is accepted")
    void uiD16_minimumDepositAccepted() {
        openDashboard(ACC_VERIFIED);
        deposit("0.01");

        assertNotification("Deposit successful: $0.01 added to ACC-1001.", "alert-success");
        assertEquals("$2,500.01", text("accountBalance"));
    }

    @Test
    @DisplayName("UI-D-17: Valid withdrawal updates the balance, shows a success notification and records activity")
    void uiD17_validWithdrawalUpdatesBalance() {
        openDashboard(ACC_VERIFIED);
        withdraw("200.50");

        assertNotification("Withdrawal successful: $200.50 withdrawn from ACC-1001.", "alert-success");
        assertEquals("$2,299.50", text("accountBalance"));
        assertEquals("", fieldValue("amountInput"), "Amount input cleared after success");
        String row = firstActivityRowText();
        assertTrue(row.contains("Withdrawal"), "Recent activity type: " + row);
        assertTrue(row.contains("$200.50"), "Recent activity amount: " + row);
    }

    @Test
    @DisplayName("UI-D-18: Withdrawal equal to the full balance is accepted and leaves $0.00")
    void uiD18_withdrawalEqualToBalanceAccepted() {
        openDashboard(ACC_VERIFIED);
        withdraw("2500.00");

        assertNotification("Withdrawal successful: $2,500.00 withdrawn from ACC-1001.", "alert-success");
        assertEquals("$0.00", text("accountBalance"));
        assertTrue(firstActivityRowText().contains("$2,500.00"));
    }

    @Test
    @DisplayName("UI-D-19: Withdrawal above the balance is rejected, shows an error and leaves the balance unchanged")
    void uiD19_withdrawalAboveBalanceRejected() {
        openDashboard(ACC_VERIFIED);
        withdraw("2500.01");

        assertNotification(MSG_WITHDRAW_FAILED, "alert-error");
        assertTrue(hasClass(el("notificationBox"), "alert-error"));
        assertEquals("$2,500.00", text("accountBalance"));
        assertEquals(1L, storedTransactionCount(), "No transaction recorded for a failed withdrawal");
    }

    @Test
    @DisplayName("UI-D-20: Suspended account can still deposit (edited spec keeps Deposit enabled)")
    void uiD20_depositAllowedWhileSuspended() {
        openDashboard(ACC_SUSPENDED);
        deposit("100.00");

        assertNotification("Deposit successful: $100.00 added to ACC-1002.", "alert-success");
        assertEquals("$950.00", text("accountBalance"));
        assertTrue(el("depositBtn").isEnabled(), "Deposit remains enabled after deposit");
        assertTrue(isDisabled("withdrawBtn"), "Withdraw still disabled");
        assertTrue(isDisabled("transferBtn"), "Transfer still disabled");
    }

    // ------------------------------------------------------------------
    // Transfer behaviour (UI-D-21 to UI-D-31)
    // ------------------------------------------------------------------

    @Test
    @DisplayName("UI-D-21: Valid transfer debits the source, credits the target, and shows both activity entries")
    void uiD21_validTransferUpdatesBothAccounts() {
        openDashboard(ACC_VERIFIED);
        transfer("200.00", ACC_SUSPENDED);

        assertNotification("Transfer successful: $200.00 sent to ACC-1002.", "alert-success");
        assertEquals("$2,300.00", text("accountBalance"));
        assertEquals("$200.00 / $1,000.00", dailyUsage());
        assertEquals("", fieldValue("amountInput"));
        assertEquals("", fieldValue("targetAccountInput"));
        String sourceRow = firstActivityRowText();
        assertTrue(sourceRow.contains("Transfer Out"), "Source activity type: " + sourceRow);
        assertTrue(sourceRow.contains("$200.00"), "Source activity amount: " + sourceRow);
        assertTrue(sourceRow.contains("To ACC-1002"), "Source activity detail: " + sourceRow);

        openDashboard(ACC_SUSPENDED);
        assertEquals("$1,050.00", text("accountBalance"), "Target balance after transfer");
        String targetRow = firstActivityRowText();
        assertTrue(targetRow.contains("Transfer In"), "Target activity type: " + targetRow);
        assertTrue(targetRow.contains("$200.00"), "Target activity amount: " + targetRow);
        assertTrue(targetRow.contains("From ACC-1001"), "Target activity detail: " + targetRow);
    }

    @Test
    @DisplayName("UI-D-22: Transfer with a blank target shows the inline 'Please enter a target account number.' error")
    void uiD22_transferBlankTargetRejectedInline() {
        openDashboard(ACC_VERIFIED);
        transfer("100.00", "");

        assertEquals("Please enter a target account number.", text("targetError"));
        assertTrue(hasClass(el("targetAccountInput"), "invalid"));
        assertNotification("Please enter a target account number.", "alert-error");
        assertEquals("$2,500.00", text("accountBalance"));
        assertEquals("$0.00 / $1,000.00", dailyUsage());
        assertEquals(1L, storedTransactionCount());
    }

    @Test
    @DisplayName("UI-D-23: Transfer to a non-existent target is rejected with 'Transfer failed: Account not found.'")
    void uiD23_transferUnknownTargetRejected() {
        openDashboard(ACC_VERIFIED);
        transfer("100.00", "ACC-9999");

        assertNotification("Transfer failed: Account not found.", "alert-error");
        assertEquals("$2,500.00", text("accountBalance"));
        assertEquals("$0.00 / $1,000.00", dailyUsage());
        assertEquals(1L, storedTransactionCount());
    }

    @Test
    @DisplayName("UI-D-24: Transfer to the same account is rejected")
    void uiD24_transferToSameAccountRejected() {
        openDashboard(ACC_VERIFIED);
        transfer("100.00", ACC_VERIFIED);

        assertNotification("Transfer failed: Cannot transfer to the same account.", "alert-error");
        assertEquals("$2,500.00", text("accountBalance"));
        assertEquals("$0.00 / $1,000.00", dailyUsage());
    }

    @Test
    @DisplayName("UI-D-25: Transfer to a Closed target is rejected with the exact spec message")
    void uiD25_transferToClosedTargetRejected() {
        openDashboard(ACC_VERIFIED);
        transfer("100.00", ACC_CLOSED);

        assertEquals(MSG_TRANSFER_FAILED, normalizeMessage(text("notificationBox")));
        assertTrue(hasClass(el("notificationBox"), "alert-error"));
        assertEquals("$2,500.00", text("accountBalance"));
        assertEquals("$0.00 / $1,000.00", dailyUsage());
        assertEquals("Closed", storedStatus(ACC_CLOSED), "Closed target stays Closed");
        assertEquals(0.0, storedBalance(ACC_CLOSED), 0.001, "Closed target balance unchanged");
    }

    @Test
    @DisplayName("UI-D-26: Transfer to an Unverified target is rejected (derived: Unverified cannot receive money)")
    void uiD26_transferToUnverifiedTargetRejected() {
        openDashboard(ACC_VERIFIED);
        transfer("100.00", ACC_UNVERIFIED);

        assertEquals(MSG_TRANSFER_FAILED, normalizeMessage(text("notificationBox")));
        assertEquals("$2,500.00", text("accountBalance"));
        assertEquals("$0.00 / $1,000.00", dailyUsage());
        assertEquals(0.0, storedBalance(ACC_UNVERIFIED), 0.001);
    }

    @Test
    @DisplayName("UI-D-27: Transfer above the $1,000.00 per-transaction limit is rejected with the exact spec message")
    void uiD27_transferAboveSingleLimitRejected() {
        openDashboard(ACC_VERIFIED);
        transfer("1000.01", ACC_SUSPENDED);

        assertEquals(MSG_TRANSFER_FAILED, normalizeMessage(text("notificationBox")));
        assertTrue(hasClass(el("notificationBox"), "alert-error"));
        assertEquals("$2,500.00", text("accountBalance"));
        assertEquals("$0.00 / $1,000.00", dailyUsage());
        assertEquals(1L, storedTransactionCount());
    }

    @Test
    @DisplayName("UI-D-28: Transfer exactly at the $1,000.00 limit is accepted")
    void uiD28_transferAtLimitAccepted() {
        openDashboard(ACC_VERIFIED);
        transfer("1000.00", ACC_SUSPENDED);

        assertNotification("Transfer successful: $1,000.00 sent to ACC-1002.", "alert-success");
        assertEquals("$1,500.00", text("accountBalance"));
        assertEquals("$1,000.00 / $1,000.00", dailyUsage());
        assertEquals("$1,850.00", String.valueOf(js(
                "return window.BankApp.formatCurrency(window.BankApp.findAccount(window.BankApp.loadState(), 'ACC-1002').balance);")));
    }

    @Test
    @DisplayName("UI-D-29: Second same-day transfer that would exceed the daily $1,000.00 limit is rejected (also after reload)")
    void uiD29_secondTransferExceedingDailyLimitRejected() {
        openDashboard(ACC_VERIFIED);
        transfer("600.00", ACC_SUSPENDED);
        assertNotification("Transfer successful: $600.00 sent to ACC-1002.", "alert-success");
        assertEquals("$1,900.00", text("accountBalance"));
        assertEquals("$600.00 / $1,000.00", dailyUsage());

        reload(); // the daily counter must survive a page reload
        assertEquals("$600.00 / $1,000.00", dailyUsage(), "Daily usage persists across reload");

        transfer("500.00", ACC_SUSPENDED);
        assertEquals(MSG_TRANSFER_FAILED, normalizeMessage(text("notificationBox")));
        assertTrue(hasClass(el("notificationBox"), "alert-error"));
        assertEquals("$1,900.00", text("accountBalance"), "Balance unchanged after blocked daily-limit transfer");
        assertEquals("$600.00 / $1,000.00", dailyUsage());
    }

    @Test
    @DisplayName("UI-D-30: Several same-day transfers summing exactly to the $1,000.00 daily limit are accepted")
    void uiD30_transfersSummingExactlyToDailyLimitAccepted() {
        openDashboard(ACC_VERIFIED);

        transfer("600.00", ACC_SUSPENDED);
        assertNotification("Transfer successful: $600.00 sent to ACC-1002.", "alert-success");
        assertEquals("$1,900.00", text("accountBalance"));

        transfer("400.00", ACC_SUSPENDED);
        assertNotification("Transfer successful: $400.00 sent to ACC-1002.", "alert-success");
        assertEquals("$1,500.00", text("accountBalance"));
        assertEquals("$1,000.00 / $1,000.00", dailyUsage());
    }

    @Test
    @DisplayName("UI-D-31: Transfer above the available balance (but within the limit) is rejected with the spec message")
    void uiD31_transferAboveBalanceRejected() {
        openDashboard(ACC_VERIFIED);
        withdraw("2000.00");
        assertNotification("Withdrawal successful: $2,000.00 withdrawn from ACC-1001.", "alert-success");
        assertEquals("$500.00", text("accountBalance"));

        transfer("600.00", ACC_SUSPENDED);

        assertEquals(MSG_TRANSFER_FAILED, normalizeMessage(text("notificationBox")));
        assertTrue(hasClass(el("notificationBox"), "alert-error"));
        assertEquals("$500.00", text("accountBalance"), "Balance unchanged when transfer exceeds balance");
        assertEquals("$0.00 / $1,000.00", dailyUsage(), "Failed transfer must not consume the daily limit");
    }
}
