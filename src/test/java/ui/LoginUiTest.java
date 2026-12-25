package ui;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.Select;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Section C - UI tests for the Login &amp; Role Selection page (pages/login.html).
 *
 * <p>Oracle: edited GUI specification (Fall 2026), Page 1. All expected messages and validation
 * rules are taken from that document.</p>
 */
@Tag("ui")
class LoginUiTest extends UiTestBase {

    private static final String BLANK_ID = "Client ID cannot be blank.";
    private static final String BAD_ID_FORMAT = "Invalid format. Expected format: ACC-XXXX.";
    private static final String PASSWORD_TOO_SHORT = "Password must be at least 4 characters long.";
    private static final String PASSWORD_TOO_LONG = "Password cannot exceed 8 characters.";
    private static final String PASSWORD_NOT_ALNUM = "Password must contain alphanumeric characters only.";
    private static final String ROLE_NOT_SELECTED = "Please select a user role.";

    private static void assertStillOnLoginPage() {
        assertTrue(currentUrl().contains("login.html"),
                "Expected to remain on login.html, but URL was: " + currentUrl());
    }

    @Test
    @DisplayName("UI-L-01: Login page shows Client ID, Password/PIN, Role, Login button and error label")
    void uiL01_loginPageShowsRequiredElements() {
        open("login.html");

        WebElement clientId = el("clientId");
        WebElement password = el("password");
        WebElement loginBtn = el("loginBtn");

        assertEquals("text", clientId.getDomAttribute("type"), "Client ID field type");
        assertEquals("password", password.getDomAttribute("type"), "Password field type");
        assertTrue(loginBtn.isDisplayed(), "Login button must be visible");
        assertEquals("Login", loginBtn.getText().trim());
        assertEquals("submit", loginBtn.getDomAttribute("type"));

        Select role = new Select(el("role"));
        List<String> roleValues = role.getOptions().stream().map(o -> o.getDomAttribute("value")).toList();
        assertEquals(List.of("", "Client", "Administrator"), roleValues,
                "Role dropdown must offer Client and Administrator (plus the placeholder)");

        assertFalse(el("errorLabel").isDisplayed(), "Error label must be hidden before a failed submit");

        assertEquals("Client ID", driver.findElement(By.cssSelector("label[for='clientId']")).getText().trim());
        assertEquals("Password / PIN", driver.findElement(By.cssSelector("label[for='password']")).getText().trim());
        assertEquals("Role", driver.findElement(By.cssSelector("label[for='role']")).getText().trim());
    }

    @Test
    @DisplayName("UI-L-02: Blank Client ID shows 'Client ID cannot be blank.' and prevents login")
    void uiL02_blankClientIdShowsExactError() {
        open("login.html");
        submitLogin("", "1234", "Client");

        assertStillOnLoginPage();
        assertTrue(el("errorLabel").isDisplayed(), "Banner error must be visible");
        assertEquals(BLANK_ID, text("errorLabel"), "Banner message");
        assertEquals(BLANK_ID, text("clientIdError"), "Inline message");
        assertTrue(hasClass(el("clientId"), "invalid"), "Client ID field must be marked invalid");
    }

    @Test
    @DisplayName("UI-L-03: Malformed Client IDs show 'Invalid format. Expected format: ACC-XXXX.'")
    void uiL03_malformedClientIdsShowFormatError() {
        List<String> malformedIds = List.of(
                "ACC1001",     // missing hyphen
                "acc-1001",    // lower-case prefix (case-sensitive, assumption Q7)
                "ACC-ABCD",    // letters in digit positions
                "ACC-100A",    // trailing letter
                "ACC_1001",    // wrong separator
                "ACC-1001!"    // extra symbol
        );
        List<Executable> checks = new ArrayList<>();
        for (String badId : malformedIds) {
            checks.add(() -> {
                open("login.html");
                submitLogin(badId, "1234", "Client");
                assertStillOnLoginPage();
                assertEquals(BAD_ID_FORMAT, text("errorLabel"), "Banner for Client ID '" + badId + "'");
                assertEquals(BAD_ID_FORMAT, text("clientIdError"), "Inline for Client ID '" + badId + "'");
                assertTrue(hasClass(el("clientId"), "invalid"), "Invalid class for '" + badId + "'");
            });
        }
        assertAll(checks);
    }

    @Test
    @DisplayName("UI-L-04: Client ID length boundaries: 7 and 9 characters are rejected")
    void uiL04_clientIdLengthBoundariesRejected() {
        List<String> outOfBoundIds = List.of("ACC-100", "ACC-10001");
        List<Executable> checks = new ArrayList<>();
        for (String badId : outOfBoundIds) {
            checks.add(() -> {
                open("login.html");
                submitLogin(badId, "1234", "Client");
                assertStillOnLoginPage();
                assertEquals(BAD_ID_FORMAT, text("errorLabel"), "Banner for length " + badId.length());
                assertEquals(BAD_ID_FORMAT, text("clientIdError"), "Inline for length " + badId.length());
            });
        }
        assertAll(checks);
    }

    @Test
    @DisplayName("UI-L-05: Client ID with surrounding whitespace is trimmed and accepted (observed behaviour)")
    void uiL05_surroundingWhitespaceInClientIdIsTrimmed() {
        open("login.html");
        submitLogin("  ACC-1001  ", "1234", "Client");

        waitForUrl("dashboard.html");
        assertTrue(currentUrl().contains("dashboard.html"), "Trimmed existing Client ID should reach the dashboard");
        assertEquals("ACC-1001", text("accountNumber"));
    }

    @Test
    @DisplayName("UI-L-06: Password shorter than 4 characters (including blank) shows the too-short error")
    void uiL06_passwordTooShortShowsExactError() {
        List<String> shortPasswords = List.of("", "1", "123");
        List<Executable> checks = new ArrayList<>();
        for (String shortPassword : shortPasswords) {
            checks.add(() -> {
                open("login.html");
                submitLogin(ACC_VERIFIED, shortPassword, "Client");
                assertStillOnLoginPage();
                assertEquals(PASSWORD_TOO_SHORT, text("errorLabel"), "Banner for password '" + shortPassword + "'");
                assertEquals(PASSWORD_TOO_SHORT, text("passwordError"), "Inline for password '" + shortPassword + "'");
                assertTrue(hasClass(el("password"), "invalid"));
            });
        }
        assertAll(checks);
    }

    @Test
    @DisplayName("UI-L-07: Password minimum boundary (4 numeric PIN characters) is accepted")
    void uiL07_passwordMinimumBoundaryAccepted() {
        open("login.html");
        submitLogin(ACC_VERIFIED, "9081", "Client");

        waitForUrl("dashboard.html");
        assertTrue(currentUrl().contains("dashboard.html"), "A 4-character numeric PIN must be accepted");
        assertEquals(ACC_VERIFIED, text("accountNumber"));
    }

    @Test
    @DisplayName("UI-L-08: Password maximum boundary (8 alphanumeric characters) is accepted")
    void uiL08_passwordMaximumBoundaryAccepted() {
        open("login.html");
        submitLogin(ACC_VERIFIED, "A1b2C3d4", "Client");

        waitForUrl("dashboard.html");
        assertTrue(currentUrl().contains("dashboard.html"), "An 8-character alphanumeric password must be accepted");
        assertEquals(ACC_VERIFIED, text("accountNumber"));
    }

    @Test
    @DisplayName("UI-L-09: Password longer than 8 characters shows 'Password cannot exceed 8 characters.'")
    void uiL09_passwordTooLongShowsExactError() {
        open("login.html");
        submitLogin(ACC_VERIFIED, "A1b2C3d45", "Client");

        assertStillOnLoginPage();
        assertEquals(PASSWORD_TOO_LONG, text("errorLabel"), "Banner message");
        assertEquals(PASSWORD_TOO_LONG, text("passwordError"), "Inline message");
        assertTrue(hasClass(el("password"), "invalid"));
    }

    @Test
    @DisplayName("UI-L-10: Passwords with special characters or spaces show the alphanumeric-only error")
    void uiL10_passwordSpecialCharactersRejected() {
        List<String> specialPasswords = List.of("12#4", "ab cd", "abc!", "1234-567", "pa ss");
        List<Executable> checks = new ArrayList<>();
        for (String specialPassword : specialPasswords) {
            checks.add(() -> {
                open("login.html");
                submitLogin(ACC_VERIFIED, specialPassword, "Client");
                assertStillOnLoginPage();
                assertEquals(PASSWORD_NOT_ALNUM, text("errorLabel"), "Banner for password '" + specialPassword + "'");
                assertEquals(PASSWORD_NOT_ALNUM, text("passwordError"), "Inline for password '" + specialPassword + "'");
            });
        }
        assertAll(checks);
    }

    @Test
    @DisplayName("UI-L-11: Submitting without selecting a role shows 'Please select a user role.'")
    void uiL11_missingRoleShowsExactError() {
        open("login.html");
        submitLogin(ACC_VERIFIED, "1234", "");

        assertStillOnLoginPage();
        assertEquals(ROLE_NOT_SELECTED, text("errorLabel"), "Banner message");
        assertEquals(ROLE_NOT_SELECTED, text("roleError"), "Inline message");
        assertTrue(hasClass(el("role"), "invalid"), "Role dropdown must be marked invalid");
    }

    @Test
    @DisplayName("UI-L-12: Multiple invalid fields show every inline error; banner shows the first error in spec order")
    void uiL12_multipleErrorsAllInlineAndBannerShowsFirst() {
        open("login.html");
        click("loginBtn"); // completely empty form

        assertStillOnLoginPage();
        assertEquals(BLANK_ID, text("clientIdError"), "Client ID inline error");
        assertEquals(PASSWORD_TOO_SHORT, text("passwordError"), "Password inline error");
        assertEquals(ROLE_NOT_SELECTED, text("roleError"), "Role inline error");
        assertEquals(BLANK_ID, text("errorLabel"), "Banner shows the first error (assumption Q8)");
        assertTrue(hasClass(el("clientId"), "invalid"));
        assertTrue(hasClass(el("password"), "invalid"));
        assertTrue(hasClass(el("role"), "invalid"));
    }

    @Test
    @DisplayName("UI-L-13: Valid Client login routes to dashboard.html with the client's Verified account summary")
    void uiL13_validClientLoginRoutesToVerifiedDashboard() {
        open("login.html");
        submitLogin(ACC_VERIFIED, "1234", "Client");

        waitForUrl("dashboard.html");
        assertTrue(currentUrl().contains("dashboard.html"), "Client role must land on dashboard.html");
        assertEquals("Hamzah Elleithy", text("ownerName"));
        assertEquals(ACC_VERIFIED, text("accountNumber"));
        assertEquals("$2,500.00", text("accountBalance"));
        assertEquals("Verified", text("accountStatus"));
        capture("passes/UI-L-13_client_login_verified_dashboard");
    }

    @Test
    @DisplayName("UI-L-14: Client login for a Suspended account routes to dashboard.html showing Suspended and locked actions")
    void uiL14_suspendedClientLoginRoutesToSuspendedDashboard() {
        open("login.html");
        submitLogin(ACC_SUSPENDED, "1234", "Client");

        waitForUrl("dashboard.html");
        assertTrue(currentUrl().contains("dashboard.html"));
        assertEquals("Sara Mansour", text("ownerName"));
        assertEquals("$850.00", text("accountBalance"));
        assertEquals("Suspended", text("accountStatus"));
        assertTrue(el("depositBtn").isEnabled(), "Deposit stays available for Suspended (edited spec)");
        assertTrue(isDisabled("withdrawBtn"), "Withdraw must be disabled for Suspended");
        assertTrue(isDisabled("transferBtn"), "Transfer must be disabled for Suspended");
    }

    @Test
    @DisplayName("UI-L-15: Administrator login routes to admin.html and shows the account table")
    void uiL15_validAdminLoginRoutesToAdminPage() {
        open("login.html");
        submitLogin(ACC_ADMIN, "1234", "Administrator");

        waitForUrl("admin.html");
        assertTrue(currentUrl().contains("admin.html"), "Administrator role must land on admin.html");
        assertEquals("Admin (ACC-9001)", text("topbarAdmin"));
        assertEquals(4, driver.findElements(By.cssSelector("#accountsTableBody tr[data-row-account]")).size(),
                "Admin table must list the four demo accounts");
        assertTrue(text("accountsTableBody").contains(ACC_VERIFIED));
        capture("passes/UI-L-15_admin_console");
    }

    @Test
    @DisplayName("UI-L-16: Well-formed but unknown Client ID does not log in and shows an account-not-found error")
    void uiL16_unknownClientIdIsRejectedWithVisibleError() {
        open("login.html");
        submitLogin("ACC-9999", "1234", "Client");

        assertStillOnLoginPage();
        assertTrue(el("errorLabel").isDisplayed(), "Error banner must be visible for an unknown account");
        assertTrue(text("errorLabel").contains("Account not found"),
                "Expected an account-not-found message, actual: '" + text("errorLabel") + "'");
        assertEquals(text("errorLabel"), text("clientIdError"), "Inline error mirrors the banner");
    }
}
