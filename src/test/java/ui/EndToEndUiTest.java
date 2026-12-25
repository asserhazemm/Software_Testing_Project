package ui;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.WindowType;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Section C - End-to-end UI flows across the three pages.
 *
 * <p>These tests cover real user journeys (login -&gt; transact -&gt; logout) and the edited
 * specification's "Real-time UI Refresh" requirement: suspending an account in the Admin Console
 * must immediately lock that client's dashboard features. The live-refresh tests open the dashboard
 * and the admin console in two tabs of the same browser so the page's {@code storage} listener is
 * exercised exactly as a real user would.</p>
 */
@Tag("ui")
class EndToEndUiTest extends UiTestBase {

    private static void loginOnLoginPage(String clientId, String password, String role, String expectedUrlPart) {
        open("login.html");
        submitLogin(clientId, password, role);
        waitForUrl(expectedUrlPart);
        assertTrue(currentUrl().contains(expectedUrlPart), "Expected to land on " + expectedUrlPart);
    }

    private static String adminStatusOf(String accountNumber) {
        return adminRow(accountNumber).findElement(By.cssSelector("td .status-badge")).getText().trim();
    }

    @Test
    @DisplayName("UI-E-01: Client login -> deposit $50.25 -> reload keeps balance -> logout returns to login")
    void uiE01_clientLoginDepositReloadLogoutJourney() {
        loginOnLoginPage(ACC_VERIFIED, "1234", "Client", "dashboard.html");
        assertEquals("$2,500.00", text("accountBalance"));

        deposit("50.25");
        assertEquals("Deposit successful: $50.25 added to ACC-1001.", text("notificationBox"));
        assertEquals("$2,550.25", text("accountBalance"));

        reload();
        assertEquals("$2,550.25", text("accountBalance"), "Balance must survive a reload");
        assertTrue(driver.findElement(By.cssSelector("#txHistoryBody tr")).getText().contains("$50.25"));

        click("logoutBtn");
        waitForUrl("login.html");
        assertTrue(currentUrl().contains("login.html"), "Logout must return to login.html");
        assertNull(js("return window.BankApp.getSession();"), "Session cleared after logout");
    }

    @Test
    @DisplayName("UI-E-02: Admin Suspend in tab 2 immediately turns the open ACC-1001 dashboard Suspended and disables Withdraw/Transfer")
    void uiE02_adminSuspendLocksOpenDashboardInRealTime() {
        loginOnLoginPage(ACC_VERIFIED, "1234", "Client", "dashboard.html");
        String dashboardHandle = driver.getWindowHandle();
        assertEquals("Verified", text("accountStatus"));
        assertTrue(el("withdrawBtn").isEnabled());
        assertTrue(el("transferBtn").isEnabled());

        // Second tab: administrator console, logged in as Administrator.
        driver.switchTo().newWindow(WindowType.TAB);
        loginOnLoginPage(ACC_ADMIN, "1234", "Administrator", "admin.html");
        assertEquals("Admin (ACC-9001)", text("topbarAdmin"));

        adminButton(ACC_VERIFIED, "Violation").click();
        assertEquals("Suspended", adminStatusOf(ACC_VERIFIED), "Admin table row must update instantly");
        assertEquals("ACC-1001 updated: Verified → Suspended (Violation).", text("adminNotification"));

        // Back to the already-open client dashboard: no reload, the page must already be locked.
        driver.switchTo().window(dashboardHandle);
        waitForText("accountStatus", "Suspended");

        assertEquals("Suspended", text("accountStatus"));
        assertTrue(hasClass(el("accountStatus"), "status-suspended"));
        assertEquals(ORANGE, cssColor("accountStatus"), "Dashboard badge must switch to orange");
        assertTrue(isDisabled("withdrawBtn") && !el("withdrawBtn").isEnabled(), "Withdraw locked out");
        assertTrue(isDisabled("transferBtn") && !el("transferBtn").isEnabled(), "Transfer locked out");
        assertTrue(el("depositBtn").isEnabled(), "Deposit stays enabled for Suspended");
        assertEquals("$2,500.00", text("accountBalance"), "Balance unchanged by Suspended status");
        assertEquals("Account status updated by Administrator: Suspended.", text("notificationBox"));
        assertTrue(hasClass(el("notificationBox"), "alert-warning"), "Warning notification style");
        capture("passes/UI-E-02_live_suspend_lockout");
    }

    @Test
    @DisplayName("UI-E-03: Admin Appeal in tab 2 immediately returns the open dashboard to Verified and re-enables all buttons")
    void uiE03_adminAppealRestoresOpenDashboardInRealTime() {
        loginOnLoginPage(ACC_VERIFIED, "1234", "Client", "dashboard.html");
        String dashboardHandle = driver.getWindowHandle();

        driver.switchTo().newWindow(WindowType.TAB);
        loginOnLoginPage(ACC_ADMIN, "1234", "Administrator", "admin.html");
        String adminHandle = driver.getWindowHandle();

        adminButton(ACC_VERIFIED, "Violation").click();
        assertEquals("Suspended", adminStatusOf(ACC_VERIFIED));

        // Appeal / Reinstate the now-Suspended account.
        adminButton(ACC_VERIFIED, "Appeal").click();
        assertEquals("Verified", adminStatusOf(ACC_VERIFIED));
        assertEquals("ACC-1001 updated: Suspended → Verified (Appeal).", text("adminNotification"));
        assertTrue(adminHandle.equals(driver.getWindowHandle()));

        driver.switchTo().window(dashboardHandle);
        waitForText("accountStatus", "Verified");

        assertEquals("Verified", text("accountStatus"));
        assertTrue(hasClass(el("accountStatus"), "status-verified"));
        assertEquals(GREEN, cssColor("accountStatus"));
        assertTrue(el("depositBtn").isEnabled() && el("withdrawBtn").isEnabled() && el("transferBtn").isEnabled(),
                "All three transaction buttons re-enabled after reinstatement");
        assertEquals("Account status updated by Administrator: Verified.", text("notificationBox"));
        assertTrue(hasClass(el("notificationBox"), "alert-info"), "Info notification style");
        capture("passes/UI-E-03_live_appeal_unlock");
    }

    @Test
    @DisplayName("UI-E-04: Admin Close in tab 2 immediately turns the open dashboard Closed (red) and disables all buttons")
    void uiE04_adminCloseLocksOpenDashboardInRealTime() {
        loginOnLoginPage(ACC_VERIFIED, "1234", "Client", "dashboard.html");
        String dashboardHandle = driver.getWindowHandle();

        driver.switchTo().newWindow(WindowType.TAB);
        loginOnLoginPage(ACC_ADMIN, "1234", "Administrator", "admin.html");
        adminButton(ACC_VERIFIED, "AdminClose").click();
        assertEquals("Closed", adminStatusOf(ACC_VERIFIED));

        driver.switchTo().window(dashboardHandle);
        waitForText("accountStatus", "Closed");

        assertEquals("Closed", text("accountStatus"));
        assertTrue(hasClass(el("accountStatus"), "status-closed"));
        assertEquals(RED, cssColor("accountStatus"));
        assertTrue(isDisabled("depositBtn") && isDisabled("withdrawBtn") && isDisabled("transferBtn"),
                "Every transaction button must be disabled in Closed");
        assertEquals("Account status updated by Administrator: Closed.", text("notificationBox"));
        assertTrue(hasClass(el("notificationBox"), "alert-warning"));
        capture("passes/UI-E-04_live_close_lockout");
    }

    @Test
    @DisplayName("UI-E-05: Admin Verify on Unverified ACC-1004 immediately unlocks the open dashboard")
    void uiE05_adminVerifyUnlocksOpenUnverifiedDashboardInRealTime() {
        loginOnLoginPage(ACC_UNVERIFIED, "1234", "Client", "dashboard.html");
        String dashboardHandle = driver.getWindowHandle();
        assertEquals("Unverified", text("accountStatus"));
        assertTrue(isDisabled("depositBtn") && isDisabled("withdrawBtn") && isDisabled("transferBtn"));

        driver.switchTo().newWindow(WindowType.TAB);
        loginOnLoginPage(ACC_ADMIN, "1234", "Administrator", "admin.html");
        adminButton(ACC_UNVERIFIED, "AdminVerify").click();
        assertEquals("Verified", adminStatusOf(ACC_UNVERIFIED));

        driver.switchTo().window(dashboardHandle);
        waitForText("accountStatus", "Verified");

        assertEquals("Verified", text("accountStatus"));
        assertTrue(hasClass(el("accountStatus"), "status-verified"));
        assertTrue(el("depositBtn").isEnabled() && el("withdrawBtn").isEnabled() && el("transferBtn").isEnabled(),
                "All buttons enabled once the account is Verified");
        assertEquals("Account status updated by Administrator: Verified.", text("notificationBox"));
        capture("passes/UI-E-05_live_verify_unlock");
    }

    @Test
    @DisplayName("UI-E-06: A transfer from ACC-1001 appears on ACC-1002 after logging out and signing in as ACC-1002")
    void uiE06_transferVisibleOnRecipientAfterReLogin() {
        loginOnLoginPage(ACC_VERIFIED, "1234", "Client", "dashboard.html");
        transfer("125.00", ACC_SUSPENDED);
        assertEquals("Transfer successful: $125.00 sent to ACC-1002.", text("notificationBox"));
        assertEquals("$2,375.00", text("accountBalance"));

        click("logoutBtn");
        waitForUrl("login.html");

        submitLogin(ACC_SUSPENDED, "1234", "Client");
        waitForUrl("dashboard.html");

        assertEquals(ACC_SUSPENDED, text("accountNumber"));
        assertEquals("$975.00", text("accountBalance"), "Recipient balance: $850.00 + $125.00");
        String row = driver.findElement(By.cssSelector("#txHistoryBody tr")).getText();
        assertTrue(row.contains("Transfer In"), "Recipient activity type: " + row);
        assertTrue(row.contains("$125.00"), "Recipient activity amount: " + row);
        assertTrue(row.contains("From ACC-1001"), "Recipient activity detail: " + row);
        capture("passes/UI-E-06_recipient_after_transfer");
    }
}
