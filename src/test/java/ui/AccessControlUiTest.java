package ui;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Section C - Role and access-control findings on the three GUI pages (UI-B01 and UI-B02).
 *
 * <p>Oracle (derived from the edited specification, Page 1): the login page exists so that users
 * "authenticate and enter the system with appropriate role privileges", routing Clients to the
 * Client Dashboard and Administrators to the Admin Dashboard. The tests below expect the pages to
 * enforce that privilege boundary. Every test in this class fails on the current pages and maps to
 * a logged finding in the UI bug list.</p>
 */
@Tag("ui")
class AccessControlUiTest extends UiTestBase {

    @Test
    @DisplayName("UI-S-01 [UI-B01]: admin.html opens without login and shows fully working lifecycle actions")
    void uiS01_adminPageLoadsWithoutLogin() {
        open("admin.html"); // fresh browser session: localStorage/sessionStorage were cleared, nobody logged in

        int rows = driver.findElements(By.cssSelector("#accountsTableBody tr[data-row-account]")).size();
        boolean suspendEnabled = driver.findElements(By.cssSelector("button[data-event='Violation']")).stream()
                .anyMatch(b -> b.isEnabled());
        capture("bugs/UI-B01_admin_without_login");

        assertTrue(currentUrl().contains("login.html"),
                "admin.html must require an authenticated Administrator and redirect to login.html. "
                        + "Actual: URL=" + currentUrl() + ", account rows displayed=" + rows
                        + ", Suspend button enabled=" + suspendEnabled);
    }

    @Test
    @DisplayName("UI-S-02 [UI-B01]: dashboard.html opens without login and defaults to Verified ACC-1001 with enabled transactions")
    void uiS02_dashboardLoadsWithoutLogin() {
        open("dashboard.html"); // fresh browser session: nobody logged in

        String actual = "URL=" + currentUrl() + ", owner=" + text("ownerName")
                + ", account=" + text("accountNumber") + ", balance=" + text("accountBalance")
                + ", deposit enabled=" + el("depositBtn").isEnabled();
        capture("bugs/UI-B01_dashboard_without_login");

        assertTrue(currentUrl().contains("login.html"),
                "dashboard.html must require login and redirect to login.html. Actual: " + actual);
    }

    @Test
    @DisplayName("UI-S-03 [UI-B01]: a logged-in Client can click the 'Admin Console' link and open the admin page")
    void uiS03_clientCanOpenAdminConsoleFromDashboard() {
        open("login.html");
        submitLogin(ACC_SUSPENDED, "1234", "Client");
        waitForUrl("dashboard.html");
        assertTrue(currentUrl().contains("dashboard.html"));

        driver.findElement(By.linkText("Admin Console")).click();
        int rows = driver.findElements(By.cssSelector("#accountsTableBody tr[data-row-account]")).size();
        capture("bugs/UI-B01_client_opens_admin_console");

        assertFalse(currentUrl().contains("admin.html"),
                "A Client must not be able to open the Administrator Console from the dashboard. "
                        + "Actual: URL=" + currentUrl() + ", admin account rows displayed=" + rows);
    }

    @Test
    @DisplayName("UI-S-04 [UI-B01]: choosing the Administrator role with a client account ID (ACC-1001) opens the admin page")
    void uiS04_clientAccountGainsAdminPrivilegesBySelectingRole() {
        open("login.html");
        submitLogin(ACC_VERIFIED, "1234", "Administrator");

        String actual = "URL=" + currentUrl()
                + ", topbar=" + (currentUrl().contains("admin.html") ? text("topbarAdmin") : "(not on admin page)");
        capture("bugs/UI-B01_client_id_as_admin");

        assertTrue(currentUrl().contains("login.html"),
                "A client account (ACC-1001) must not gain Administrator privileges just by selecting the "
                        + "Administrator role. Actual: " + actual);
    }

    @Test
    @DisplayName("UI-S-05 [UI-B02]: a client logged in as ACC-1002 can view and operate ACC-1001 via ?account=ACC-1001")
    void uiS05_queryParameterOverridesLoggedInClientAccount() {
        open("login.html");
        submitLogin(ACC_SUSPENDED, "1234", "Client");
        waitForUrl("dashboard.html");
        assertEquals(ACC_SUSPENDED, text("accountNumber"), "Login should show the client's own account first");
        capture("bugs/UI-B02_before_own_account");

        open("dashboard.html?account=" + ACC_VERIFIED);

        String shownAccount = text("accountNumber");
        String shownOwner = text("ownerName");
        boolean depositEnabled = el("depositBtn").isEnabled();
        capture("bugs/UI-B02_after_query_override");

        assertEquals(ACC_SUSPENDED, shownAccount,
                "A signed-in client must only see their own account (ACC-1002). Actual: showing account "
                        + shownAccount + " (" + shownOwner + "), deposit button enabled=" + depositEnabled);
    }
}
