package ui;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Section C - UI tests for the Administrator Approval &amp; Account Management page
 * (pages/admin.html).
 *
 * <p>Oracle: edited GUI specification (Fall 2026), Page 3 and the 20-cell state transition
 * matrix. The page relies on app-state.js, which holds the authoritative transition table.</p>
 */
@Tag("ui")
class AdminUiTest extends UiTestBase {

    private static final String ADMIN = "Administrator";

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private static WebElement rowStatusBadge(String accountNumber) {
        return adminRow(accountNumber).findElement(By.cssSelector("td .status-badge"));
    }

    private static List<String> auditRow(int index) {
        WebElement row = driver.findElements(By.cssSelector("#auditLogBody tr")).get(index);
        return row.findElements(By.tagName("td")).stream()
                .map(WebElement::getText)
                .map(String::trim)
                .toList();
    }

    private static int auditRowCount() {
        return driver.findElements(By.cssSelector("#auditLogBody tr")).size();
    }

    private static void assertButton(String accountNumber, String eventName, boolean expectedEnabled) {
        WebElement button = adminButton(accountNumber, eventName);
        String description = accountNumber + " [" + eventName + "]";
        if (expectedEnabled) {
            assertTrue(button.isEnabled(), description + " should be enabled");
            assertNull(button.getDomAttribute("disabled"), description + " should not carry disabled attribute");
        } else {
            assertFalse(button.isEnabled(), description + " should be disabled");
            assertNotNull(button.getDomAttribute("disabled"), description + " should carry disabled attribute");
        }
    }

    private static void assertButton4(String accountNumber, boolean verify, boolean suspend,
                                      String closeEvent, boolean close, boolean appeal) {
        assertButton(accountNumber, "AdminVerify", verify);
        assertButton(accountNumber, "Violation", suspend);
        assertButton(accountNumber, closeEvent, close);
        assertButton(accountNumber, "Appeal", appeal);
    }

    /** Calls BankApp.transitionAccountStatus directly and returns [ok, message, statusAfter]. */
    private static List<Object> forceTransition(String accountNumber, String eventName) {
        @SuppressWarnings("unchecked")
        List<Object> result = (List<Object>) js(
                "var r = window.BankApp.transitionAccountStatus(arguments[0], arguments[1], 'Administrator');"
                        + "var a = window.BankApp.findAccount(window.BankApp.loadState(), arguments[0]);"
                        + "return [r.ok, r.message, a ? a.status : null];",
                accountNumber, eventName);
        return result;
    }

    // ------------------------------------------------------------------
    // Rendering and 20-cell button matrix (UI-A-01 to UI-A-02)
    // ------------------------------------------------------------------

    @Test
    @DisplayName("UI-A-01: Admin table lists all four accounts with owner, balance, status badge, actions and an audit log")
    void uiA01_adminTableAndAuditLogRender() {
        open("admin.html");

        List<WebElement> headerCells = driver.findElements(
                By.cssSelector("section[aria-labelledby='accountsTitle'] thead th"));
        List<String> headers = headerCells.stream().map(h -> h.getText().trim().toLowerCase()).toList();
        assertEquals(List.of("account number", "owner", "balance", "status", "lifecycle actions"), headers);

        List<WebElement> rows = driver.findElements(By.cssSelector("#accountsTableBody tr[data-row-account]"));
        assertEquals(4, rows.size(), "Four demo accounts must be listed");
        List<String> accountNumbers = rows.stream().map(r -> r.getDomAttribute("data-row-account")).toList();
        assertEquals(List.of(ACC_VERIFIED, ACC_SUSPENDED, ACC_CLOSED, ACC_UNVERIFIED), accountNumbers);

        assertTrue(adminRow(ACC_VERIFIED).getText().contains("Hamzah Elleithy"));
        assertTrue(adminRow(ACC_VERIFIED).getText().contains("$2,500.00"));
        assertTrue(adminRow(ACC_SUSPENDED).getText().contains("Sara Mansour"));
        assertTrue(adminRow(ACC_SUSPENDED).getText().contains("$850.00"));
        assertTrue(adminRow(ACC_CLOSED).getText().contains("Omar Hassan"));
        assertTrue(adminRow(ACC_UNVERIFIED).getText().contains("Lina Farouk"));

        WebElement verifiedBadge = rowStatusBadge(ACC_VERIFIED);
        assertEquals("Verified", verifiedBadge.getText().trim());
        assertTrue(hasClass(verifiedBadge, "status-verified"));
        assertEquals("Suspended", rowStatusBadge(ACC_SUSPENDED).getText().trim());
        assertTrue(hasClass(rowStatusBadge(ACC_SUSPENDED), "status-suspended"));
        assertEquals("Closed", rowStatusBadge(ACC_CLOSED).getText().trim());
        assertTrue(hasClass(rowStatusBadge(ACC_CLOSED), "status-closed"));
        assertEquals("Unverified", rowStatusBadge(ACC_UNVERIFIED).getText().trim());
        assertTrue(hasClass(rowStatusBadge(ACC_UNVERIFIED), "status-unverified"));

        // Every row exposes the four lifecycle action buttons.
        for (String account : List.of(ACC_VERIFIED, ACC_SUSPENDED, ACC_CLOSED, ACC_UNVERIFIED)) {
            assertEquals(4, adminRow(account).findElements(By.cssSelector("button[data-event]")).size(),
                    "Action buttons for " + account);
        }

        assertTrue(driver.findElement(By.id("auditTitle")).isDisplayed());
        assertEquals(1, auditRowCount(), "Seeded audit log has one Initialize entry");
        List<String> seed = auditRow(0);
        assertEquals("SYSTEM", seed.get(1));
        assertEquals("Initialize", seed.get(2));
        assertEquals("OK", seed.get(5));
        capture("passes/UI-A-01_admin_table_and_audit_log");
    }

    @Test
    @DisplayName("UI-A-02: All 16 action-button states follow the transition matrix (20-cell matrix, collapsed events)")
    void uiA02_actionButtonsFollowTransitionMatrix() {
        open("admin.html");

        // Unverified: Verify and Reject/Close enabled; Suspend and Appeal disabled.
        assertButton4(ACC_UNVERIFIED, true, false, "AdminReject", true, false);
        assertEquals("Reject / Close", adminButton(ACC_UNVERIFIED, "AdminReject").getText().trim());
        // Verified: Suspend and Close enabled; Verify and Appeal disabled.
        assertButton4(ACC_VERIFIED, false, true, "AdminClose", true, false);
        assertEquals("Close", adminButton(ACC_VERIFIED, "AdminClose").getText().trim());
        // Suspended: Close and Appeal enabled; Verify and Suspend disabled.
        assertButton4(ACC_SUSPENDED, false, false, "AdminClose", true, true);
        // Closed: every action disabled (terminal state).
        assertButton4(ACC_CLOSED, false, false, "AdminClose", false, false);

        assertEquals("Verify", adminButton(ACC_VERIFIED, "AdminVerify").getText().trim());
        assertEquals("Suspend", adminButton(ACC_VERIFIED, "Violation").getText().trim());
        assertEquals("Appeal / Reinstate", adminButton(ACC_SUSPENDED, "Appeal").getText().trim());
    }

    // ------------------------------------------------------------------
    // Valid transitions through the UI (UI-A-03 to UI-A-08)
    // ------------------------------------------------------------------

    @Test
    @DisplayName("UI-A-03: Clicking Verify on Unverified ACC-1004 moves it to Verified, updates its buttons and logs the audit entry")
    void uiA03_verifyUnverifiedAccount() {
        open("admin.html");
        adminButton(ACC_UNVERIFIED, "AdminVerify").click();

        WebElement badge = rowStatusBadge(ACC_UNVERIFIED);
        assertEquals("Verified", badge.getText().trim());
        assertTrue(hasClass(badge, "status-verified"));
        assertNotification("ACC-1004 updated: Unverified → Verified (AdminVerify).", "alert-success");
        assertButton4(ACC_UNVERIFIED, false, true, "AdminClose", true, false);

        List<String> audit = auditRow(0);
        assertEquals(ACC_UNVERIFIED, audit.get(1));
        assertEquals("AdminVerify", audit.get(2));
        assertEquals("Unverified -> Verified", audit.get(3));
        assertEquals(ADMIN, audit.get(4));
        assertEquals("OK", audit.get(5));
    }

    @Test
    @DisplayName("UI-A-04: Clicking Suspend on Verified ACC-1001 updates the table row instantly and adds an OK audit entry")
    void uiA04_suspendVerifiedAccountUpdatesRowImmediately() {
        open("admin.html");
        adminButton(ACC_VERIFIED, "Violation").click();

        // No page reload here: the label must change immediately in the same DOM.
        WebElement badge = rowStatusBadge(ACC_VERIFIED);
        assertEquals("Suspended", badge.getText().trim());
        assertTrue(hasClass(badge, "status-suspended"));
        assertNotification("ACC-1001 updated: Verified → Suspended (Violation).", "alert-success");
        assertButton4(ACC_VERIFIED, false, false, "AdminClose", true, true);

        List<String> audit = auditRow(0);
        assertEquals(ACC_VERIFIED, audit.get(1));
        assertEquals("Violation", audit.get(2));
        assertEquals("Verified -> Suspended", audit.get(3));
        assertEquals(ADMIN, audit.get(4));
        assertEquals("OK", audit.get(5));
        capture("passes/UI-A-04_admin_suspend_immediate_refresh");
    }

    @Test
    @DisplayName("UI-A-05: Clicking Close on Verified ACC-1001 moves it to Closed and disables every lifecycle action")
    void uiA05_closeVerifiedAccount() {
        open("admin.html");
        adminButton(ACC_VERIFIED, "AdminClose").click();

        WebElement badge = rowStatusBadge(ACC_VERIFIED);
        assertEquals("Closed", badge.getText().trim());
        assertTrue(hasClass(badge, "status-closed"));
        assertNotification("ACC-1001 updated: Verified → Closed (AdminClose).", "alert-success");
        assertButton4(ACC_VERIFIED, false, false, "AdminClose", false, false);

        List<String> audit = auditRow(0);
        assertEquals("AdminClose", audit.get(2));
        assertEquals("Verified -> Closed", audit.get(3));
        assertEquals("OK", audit.get(5));
    }

    @Test
    @DisplayName("UI-A-06: Clicking Reject / Close on Unverified ACC-1004 moves it to Closed and logs AdminReject")
    void uiA06_rejectUnverifiedAccount() {
        open("admin.html");
        adminButton(ACC_UNVERIFIED, "AdminReject").click();

        WebElement badge = rowStatusBadge(ACC_UNVERIFIED);
        assertEquals("Closed", badge.getText().trim());
        assertTrue(hasClass(badge, "status-closed"));
        assertNotification("ACC-1004 updated: Unverified → Closed (AdminReject).", "alert-success");
        assertButton4(ACC_UNVERIFIED, false, false, "AdminClose", false, false);

        List<String> audit = auditRow(0);
        assertEquals("AdminReject", audit.get(2));
        assertEquals("Unverified -> Closed", audit.get(3));
        assertEquals("OK", audit.get(5));
    }

    @Test
    @DisplayName("UI-A-07: Clicking Appeal / Reinstate on Suspended ACC-1002 returns it to Verified and logs the appeal")
    void uiA07_appealSuspendedAccount() {
        open("admin.html");
        adminButton(ACC_SUSPENDED, "Appeal").click();

        WebElement badge = rowStatusBadge(ACC_SUSPENDED);
        assertEquals("Verified", badge.getText().trim());
        assertTrue(hasClass(badge, "status-verified"));
        assertNotification("ACC-1002 updated: Suspended → Verified (Appeal).", "alert-success");
        assertButton4(ACC_SUSPENDED, false, true, "AdminClose", true, false);

        List<String> audit = auditRow(0);
        assertEquals(ACC_SUSPENDED, audit.get(1));
        assertEquals("Appeal", audit.get(2));
        assertEquals("Suspended -> Verified", audit.get(3));
        assertEquals("OK", audit.get(5));
    }

    @Test
    @DisplayName("UI-A-08: Clicking Close on Suspended ACC-1002 moves it to Closed and disables every lifecycle action")
    void uiA08_closeSuspendedAccount() {
        open("admin.html");
        adminButton(ACC_SUSPENDED, "AdminClose").click();

        WebElement badge = rowStatusBadge(ACC_SUSPENDED);
        assertEquals("Closed", badge.getText().trim());
        assertTrue(hasClass(badge, "status-closed"));
        assertNotification("ACC-1002 updated: Suspended → Closed (AdminClose).", "alert-success");
        assertButton4(ACC_SUSPENDED, false, false, "AdminClose", false, false);

        List<String> audit = auditRow(0);
        assertEquals("AdminClose", audit.get(2));
        assertEquals("Suspended -> Closed", audit.get(3));
        assertEquals("OK", audit.get(5));
    }

    // ------------------------------------------------------------------
    // Illegal transitions blocked (UI-A-09 to UI-A-10)
    // ------------------------------------------------------------------

    @Test
    @DisplayName("UI-A-09: All 14 illegal state/event combinations are blocked when invoked programmatically; statuses stay unchanged")
    void uiA09_illegalTransitionsBlockedByStateLayer() {
        open("admin.html");

        String[][] illegalTransitions = {
                {ACC_UNVERIFIED, "AdminClose"}, {ACC_UNVERIFIED, "Violation"}, {ACC_UNVERIFIED, "Appeal"},
                {ACC_VERIFIED, "AdminVerify"}, {ACC_VERIFIED, "AdminReject"}, {ACC_VERIFIED, "Appeal"},
                {ACC_SUSPENDED, "AdminVerify"}, {ACC_SUSPENDED, "AdminReject"}, {ACC_SUSPENDED, "Violation"},
                {ACC_CLOSED, "AdminVerify"}, {ACC_CLOSED, "AdminReject"}, {ACC_CLOSED, "Violation"},
                {ACC_CLOSED, "AdminClose"}, {ACC_CLOSED, "Appeal"}
        };
        String[] expectedStatus = {"Unverified", "Verified", "Suspended", "Closed"};
        String[] accounts = {ACC_UNVERIFIED, ACC_VERIFIED, ACC_SUSPENDED, ACC_CLOSED};

        List<Executable> checks = new ArrayList<>();
        for (String[] pair : illegalTransitions) {
            checks.add(() -> {
                String account = pair[0];
                String event = pair[1];
                String before = String.valueOf(js(
                        "return window.BankApp.findAccount(window.BankApp.loadState(), arguments[0]).status;", account));
                List<Object> result = forceTransition(account, event);
                assertFalse(Boolean.TRUE.equals(result.get(0)),
                        account + " + " + event + " is illegal and must be blocked");
                assertTrue(String.valueOf(result.get(1)).startsWith("Illegal transition:"),
                        "Blocked transition should explain itself, message was: " + result.get(1));
                assertEquals(before, String.valueOf(result.get(2)),
                        account + " status must not change after illegal " + event);
            });
        }
        assertAll(checks);

        for (int i = 0; i < accounts.length; i++) {
            assertEquals(expectedStatus[i], rowStatusBadge(accounts[i]).getText().trim(),
                    "Visible status for " + accounts[i]);
        }
    }

    @Test
    @DisplayName("UI-A-10: Blocked transition (Appeal on Closed account) is recorded in the audit log as BLOCKED")
    void uiA10_blockedTransitionIsAudited() {
        open("admin.html");

        List<Object> result = forceTransition(ACC_CLOSED, "Appeal");
        assertFalse(Boolean.TRUE.equals(result.get(0)));
        assertEquals("Closed", String.valueOf(result.get(2)));
        assertEquals("Illegal transition: Cannot perform \"Appeal\" when account is Closed.", result.get(1));

        reload(); // render the JS call's audit entry
        List<String> audit = auditRow(0);
        assertEquals(ACC_CLOSED, audit.get(1));
        assertEquals("Appeal", audit.get(2));
        assertEquals("Closed -> BLOCKED (illegal transition)", audit.get(3));
        assertEquals(ADMIN, audit.get(4));
        assertEquals("BLOCKED", audit.get(5));
        assertEquals("Closed", rowStatusBadge(ACC_CLOSED).getText().trim());
    }

    // ------------------------------------------------------------------
    // Helpers around the console (UI-A-11 to UI-A-13)
    // ------------------------------------------------------------------

    @Test
    @DisplayName("UI-A-11: Reset Demo Data restores the seeded accounts and audit log")
    void uiA11_resetDemoDataRestoresDefaults() {
        open("admin.html");
        adminButton(ACC_VERIFIED, "Violation").click();
        assertEquals("Suspended", rowStatusBadge(ACC_VERIFIED).getText().trim());
        assertEquals(2, auditRowCount());

        click("resetDemoBtn");

        assertNotification("Demo accounts and audit log have been reset to their initial states.", "alert-info");
        assertEquals("Verified", rowStatusBadge(ACC_VERIFIED).getText().trim());
        assertTrue(hasClass(rowStatusBadge(ACC_VERIFIED), "status-verified"));
        assertEquals(1, auditRowCount(), "Audit log is reset to the single Initialize entry");
        assertEquals("Initialize", auditRow(0).get(2));
        assertButton4(ACC_VERIFIED, false, true, "AdminClose", true, false);
        assertEquals(2500.0, ((Number) js(
                "return window.BankApp.findAccount(window.BankApp.loadState(), 'ACC-1001').balance;")).doubleValue(), 0.001);
    }

    @Test
    @DisplayName("UI-A-12: Logout from the admin console returns to login.html and clears the session")
    void uiA12_logoutFromAdminReturnsToLoginAndClearsSession() {
        open("login.html");
        submitLogin(ACC_ADMIN, "1234", "Administrator");
        waitForUrl("admin.html");
        assertEquals("Admin (ACC-9001)", text("topbarAdmin"));

        click("logoutBtn");
        waitForUrl("login.html");

        assertTrue(currentUrl().contains("login.html"), "Logout must return to login.html");
        assertNull(js("return window.BankApp.getSession();"), "Session must be cleared on logout");
    }

    @Test
    @DisplayName("UI-A-13: After an admin login, audit entries record the actor as 'Admin (ACC-9001)'")
    void uiA13_auditLogCapturesAdminActor() {
        open("login.html");
        submitLogin(ACC_ADMIN, "1234", "Administrator");
        waitForUrl("admin.html");

        adminButton(ACC_VERIFIED, "Violation").click();

        List<String> audit = auditRow(0);
        assertEquals(ACC_VERIFIED, audit.get(1));
        assertEquals("Violation", audit.get(2));
        assertEquals("Verified -> Suspended", audit.get(3));
        assertEquals("Admin (ACC-9001)", audit.get(4));
        assertEquals("OK", audit.get(5));
        assertTrue(audit.get(0).length() > 0, "Timestamp must be present");
    }

    private static void assertNotification(String expectedMessage, String expectedClass) {
        WebElement box = el("adminNotification");
        assertTrue(box.isDisplayed(), "Admin notification must be visible");
        assertEquals(expectedMessage, box.getText().trim(), "Notification message");
        assertTrue(hasClass(box, expectedClass),
                "Notification class should contain '" + expectedClass + "', classes: " + classesOf(box));
    }
}
