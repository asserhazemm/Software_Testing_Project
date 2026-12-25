package ui;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.openqa.selenium.By;
import org.openqa.selenium.Dimension;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.Select;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Shared setup and helpers for the Section C UI tests (Selenium + headless Chrome).
 *
 * <p>Every test class launches its own Chrome session and serves the project's {@code pages/}
 * directory over a local HTTP server. {@code localStorage} is cleared before each test so the
 * default demo accounts (ACC-1001 to ACC-1004) are seeded again on the next page load.</p>
 *
 * <p>The Selenium dependency and the {@code ui} JUnit tag are declared in the root {@code pom.xml}.
 * UI tests are excluded from the normal {@code mvn test} run and can be run from IntelliJ by
 * right-clicking a test class, or from the command line with
 * {@code mvn test -Pui-tests -Dtest="*UiTest"}.</p>
 */
abstract class UiTestBase {

    protected static final String ACC_VERIFIED = "ACC-1001";
    protected static final String ACC_SUSPENDED = "ACC-1002";
    protected static final String ACC_CLOSED = "ACC-1003";
    protected static final String ACC_UNVERIFIED = "ACC-1004";
    protected static final String ACC_ADMIN = "ACC-9001";

    protected static final String GREEN = "rgb(21, 128, 61)";
    protected static final String ORANGE = "rgb(194, 65, 12)";
    protected static final String RED = "rgb(185, 28, 28)";
    protected static final String GREY = "rgb(71, 85, 105)";

    protected static final Duration WAIT = Duration.ofSeconds(5);

    protected static WebDriver driver;
    private static PagesServer server;
    protected static String baseUrl;

    @BeforeAll
    static void startBrowser() {
        server = PagesServer.start();
        baseUrl = server.baseUrl();

        ChromeOptions options = new ChromeOptions();
        options.addArguments(
                "--headless=new",
                "--window-size=1440,1000",
                "--force-device-scale-factor=1",
                "--lang=en-US",
                "--no-first-run",
                "--no-default-browser-check"
        );
        driver = new ChromeDriver(options);
        driver.manage().window().setSize(new Dimension(1440, 1000));
    }

    @AfterAll
    static void stopBrowser() {
        if (driver != null) {
            driver.quit();
        }
        if (server != null) {
            server.stop();
        }
    }

    @BeforeEach
    void resetBrowserState() {
        closeExtraWindows();
        driver.get(baseUrl + "login.html");
        js("window.localStorage.clear(); window.sessionStorage.clear();");
        driver.get(baseUrl + "login.html");
    }

    // ------------------------------------------------------------------
    // Browser navigation and elements
    // ------------------------------------------------------------------

    protected static void open(String page) {
        driver.get(baseUrl + page);
    }

    protected static void openDashboard(String accountNumber) {
        open("dashboard.html?account=" + accountNumber);
    }

    protected static void reload() {
        driver.navigate().refresh();
    }

    protected static String currentUrl() {
        return driver.getCurrentUrl();
    }

    protected static WebElement el(String id) {
        return driver.findElement(By.id(id));
    }

    protected static void type(String id, String value) {
        WebElement element = el(id);
        element.clear();
        if (value != null && !value.isEmpty()) {
            element.sendKeys(value);
        }
    }

    protected static void click(String id) {
        el(id).click();
    }

    protected static String text(String id) {
        return el(id).getText().trim();
    }

    protected static String fieldValue(String id) {
        return el(id).getDomProperty("value");
    }

    protected static String classesOf(WebElement element) {
        String classes = element.getDomAttribute("class");
        return classes == null ? "" : classes;
    }

    protected static boolean hasClass(WebElement element, String className) {
        return Arrays.asList(classesOf(element).split("\\s+")).contains(className);
    }

    protected static boolean isDisabled(WebElement element) {
        return element.getDomAttribute("disabled") != null;
    }

    protected static boolean isDisabled(String id) {
        return isDisabled(el(id));
    }

    /** Computed colour normalised to "rgb(r, g, b)" (Chrome reports opaque colours as "rgba(r, g, b, 1)"). */
    protected static String cssColor(String id) {
        String raw = el(id).getCssValue("color").trim();
        return raw.replaceAll("^rgba\\((.+),\\s*1\\)$", "rgb($1)");
    }

    protected static Object js(String script, Object... args) {
        return ((JavascriptExecutor) driver).executeScript(script, args);
    }

    protected static WebDriverWait waiting() {
        return new WebDriverWait(driver, WAIT);
    }

    protected static void waitForText(String id, String expectedText) {
        waiting().until(ExpectedConditions.textToBe(By.id(id), expectedText));
    }

    protected static void waitForAttribute(String id, String attribute, String value) {
        waiting().until(ExpectedConditions.attributeToBe(By.id(id), attribute, value));
    }

    protected static void waitForUrl(String fragment) {
        waiting().until(ExpectedConditions.urlContains(fragment));
    }

    protected static void setViewport(int width, int height) {
        driver.manage().window().setSize(new Dimension(width, height));
    }

    protected static void closeExtraWindows() {
        List<String> handles = new ArrayList<>(driver.getWindowHandles());
        if (handles.isEmpty()) {
            return;
        }
        String keep = handles.get(0);
        for (int i = 1; i < handles.size(); i++) {
            driver.switchTo().window(handles.get(i));
            driver.close();
        }
        driver.switchTo().window(keep);
    }

    // ------------------------------------------------------------------
    // Login / dashboard / admin shortcuts
    // ------------------------------------------------------------------

    protected static void selectRole(String roleValue) {
        new Select(el("role")).selectByValue(roleValue);
    }

    protected static void submitLogin(String clientId, String password, String roleValue) {
        type("clientId", clientId);
        type("password", password);
        selectRole(roleValue);
        click("loginBtn");
    }

    protected static void deposit(String amount) {
        type("amountInput", amount);
        click("depositBtn");
    }

    protected static void withdraw(String amount) {
        type("amountInput", amount);
        click("withdrawBtn");
    }

    protected static void transfer(String amount, String targetAccount) {
        type("amountInput", amount);
        type("targetAccountInput", targetAccount);
        click("transferBtn");
    }

    protected static WebElement adminRow(String accountNumber) {
        return driver.findElement(By.cssSelector("tr[data-row-account='" + accountNumber + "']"));
    }

    protected static WebElement adminButton(String accountNumber, String eventName) {
        return adminRow(accountNumber).findElement(
                By.cssSelector("button[data-account='" + accountNumber + "'][data-event='" + eventName + "']"));
    }

    /**
     * Removes a trailing full stop so messages can be compared with the quoted specification text
     * (app-state.js appends a final period to the transfer failure message).
     */
    protected static String normalizeMessage(String message) {
        String trimmed = message == null ? "" : message.trim();
        return trimmed.endsWith(".") ? trimmed.substring(0, trimmed.length() - 1) : trimmed;
    }

    // ------------------------------------------------------------------
    // Screenshots
    // ------------------------------------------------------------------

    protected static Path screenshotsDir() {
        return PagesServer.repoRoot().resolve(Path.of("deliverables", "section-c-ui-testing", "screenshots"));
    }

    /** Saves a PNG screenshot, e.g. {@code capture("bugs/UI-B03_subcent_deposit")}. */
    protected static Path capture(String relativeName) {
        try {
            String fileName = relativeName.endsWith(".png") ? relativeName : relativeName + ".png";
            Path target = screenshotsDir().resolve(fileName);
            Files.createDirectories(target.getParent());
            byte[] png = ((TakesScreenshot) driver).getScreenshotAs(OutputType.BYTES);
            Files.write(target, png);
            return target;
        } catch (IOException e) {
            throw new UncheckedIOException("Could not save screenshot " + relativeName, e);
        }
    }
}
