# Section C: UI Testing (Member 4)

**Owner:** Member 4 (UI Testing & Presentation Lead)
**Weight:** 15% of final grade (Section C)
**Automated UI suite:** [`src/test/java/ui/`](../../src/test/java/ui) — Selenium 4.33.0 + JUnit 5, headless Chrome
**Pages under test:** `pages/login.html`, `pages/dashboard.html`, `pages/admin.html` (shared state in `pages/app-state.js`, styling in `pages/styles.css`)
**Oracle:** Edited GUI specification, `Software_Testing_Term_Project_Guidelines_Fall_2026.pdf`, Sections 2–4 (the specification is the source of truth)
**Companion documents:** [UI bug list](UI_Bug_List.md) · [screenshots](screenshots) · [Section C slides](../presentation/Section%20C%20-%20UI%20Testing.pptx)

---

## 1. Summary of results

| Area | Page / layer | Tests | Pass | Fail on purpose | Logged finding |
|---|---|---:|---:|---:|---|
| Login & Validation | `login.html` | 16 | 16 | 0 | – |
| Client Dashboard | `dashboard.html` | 31 | 28 | 3 | `UI-B03` (UI-D-12), `UI-B04` (UI-D-13, UI-D-14) |
| Admin Console | `admin.html` | 13 | 13 | 0 | – |
| Role & access control | all three pages | 5 | 0 | 5 | `UI-B01` (UI-S-01 to UI-S-04), `UI-B02` (UI-S-05) |
| End-to-end & live refresh | all three pages, two tabs | 6 | 6 | 0 | – |
| **Total** | | **71** | **63** | **8** | **4 bugs** |

> **Rule used:** the specification is the source of truth. Where the pages disagree with it, the test expects the specification's behaviour, fails on purpose, and the mismatch is logged as a UI bug. The 8 failing tests map one-to-one to the 4 bugs in the [UI bug list](UI_Bug_List.md); there are no unexpected failures or errors.

| Artifact | Count | Location |
|---|---:|---|
| Selenium + JUnit 5 test classes | 5 classes, 71 tests | `src/test/java/ui/` |
| Bug screenshots (evidence for the 4 bugs) | 9 | `screenshots/bugs/` |
| Pass screenshots (key verified states) | 12 | `screenshots/passes/` |
| Exploratory / manual checklist screenshots | 8 | `screenshots/ux/` |

| Bug | Severity | Summary | Failing tests |
|---|---|---|---|
| `UI-B01` | High | No login or role gate: `admin.html` and `dashboard.html` open without logging in, a Client can open the Admin Console from the dashboard, and any client ID can take the Administrator role | UI-S-01 to UI-S-04 |
| `UI-B02` | High | `dashboard.html?account=ACC-XXXX` overrides the signed-in client's account, so a client can view and operate another client's account | UI-S-05 |
| `UI-B03` | Medium | Sub-cent amount `0.001` is accepted as a `$0.00` deposit and recorded in Recent Activity | UI-D-12 |
| `UI-B04` | Low | Non-decimal JavaScript number literals (`0x64`, `1e2`) are accepted as `$100.00` deposits | UI-D-13, UI-D-14 |

Manual and exploratory checks additionally produced five UX observations (`UX-05` to `UX-09`), one accessibility note (`A11Y-01`) and two code-review notes. They are listed in [UI_Bug_List.md](UI_Bug_List.md), kept separate from the four bugs above because they are not failures of an explicit specification rule.

---

## 2. System under test and test environment

### 2.1 Pages under test

| File | Role in the system | What Section C tests |
|---|---|---|
| `pages/login.html` | Login & Role Selection page | Required elements, Client ID format (`ACC-XXXX`), password rules (4–8 alphanumeric), role selection, exact error messages, routing to the dashboard or admin console |
| `pages/dashboard.html` | Client Dashboard | Account summary card, status label text and colour, state-dependent Deposit / Withdraw / Transfer buttons, amount and target validation, deposit / withdrawal / transfer results, notifications, recent activity, live refresh from another tab |
| `pages/admin.html` | Admin Approval & Account Management page | Account table, status badges, the 4 lifecycle action buttons per row and their enabled/disabled states, valid and illegal transitions, audit log, actor name, reset and logout |
| `pages/app-state.js` | Shared client-side store (`localStorage`) | Authoritative state transitions, feature permission matrix, amount validation, daily `$1,000.00` transfer limit, `storage` event sync |
| `pages/styles.css` | Shared styling | Status badge colours, responsive breakpoints (checked in the manual checklist) |

### 2.2 Seeded demo accounts

The pages are a standalone client-side demo. State is seeded into `localStorage` on first load and reset before every automated test.

| Account | Owner | Initial status | Initial balance | Notes |
|---|---|---|---:|---|
| `ACC-1001` | Hamzah Elleithy | Verified (green) | `$2,500.00` | All transactions enabled |
| `ACC-1002` | Sara Mansour | Suspended (orange) | `$850.00` | Deposit enabled; Withdraw and Transfer disabled |
| `ACC-1003` | Omar Hassan | Closed (red) | `$0.00` | All transactions disabled; terminal state |
| `ACC-1004` | Lina Farouk | Unverified (grey) | `$0.00` | All transactions disabled; pending approval |
| `ACC-9001` | Administrator | – | – | Log in with role **Administrator** to open `admin.html` |

### 2.3 Environment

| Item | Value |
|---|---|
| Operating system | Windows 11 (Windows NT 10.0.26300.0) |
| Browser | Google Chrome `159.0.8154.112`, driven headless (`--headless=new`), window 1440 × 1000, device scale factor 1, `--lang=en-US` |
| Driver | ChromeDriver resolved automatically by Selenium Manager (no manual driver download) |
| Java | Eclipse Temurin JDK 25.0.3 (project compiled at Maven release 17) |
| Build tool | Apache Maven 3.9.16 |
| Test stack | JUnit 5.11.4 (Jupiter), Selenium `selenium-java` 4.33.0 (test scope), Maven Surefire 3.5.2 |
| Serving the pages | Embedded `com.sun.net.httpserver.HttpServer` on `http://127.0.0.1:<ephemeral port>/` serving the repository's `pages/` folder (`src/test/java/ui/PagesServer.java`) |
| Run date | 25 December 2026 |

**Why an HTTP server and not `file://`:** the three pages share session and account state through `localStorage` and synchronise between tabs through the `storage` event. Browsers handle `file://` origins inconsistently for storage, so each test class starts the embedded server on a free loopback port. No application code was changed for testing.

---

## 3. Test approach

### 3.1 Automation design

1. **One base class, `UiTestBase`** — starts the embedded server and one headless Chrome session per test class (`@BeforeAll`), clears `localStorage` and `sessionStorage` before every test (`@BeforeEach`) so each test starts from the seeded demo data, and closes extra tabs after multi-tab tests.
2. **Real browser interaction where the user interacts** — `sendKeys`, `click`, `Select`, `getText`, `isEnabled`, computed CSS colour, DOM attributes and URL checks. Waits are explicit (`WebDriverWait`, 5 s) for redirects, live updates and text changes. No `Thread.sleep`.
3. **Bypass checks call the page's own JavaScript API** — for "automated invocation must fail" (Suspended) and for the 14 illegal transitions, the tests call `window.BankApp.processWithdrawal(...)`, `processTransfer(...)`, `transitionAccountStatus(...)` directly from the page, exactly as a user bypassing the disabled attribute in DevTools would.
4. **Two-tab tests for Real-time UI Refresh** — `driver.switchTo().newWindow(WindowType.TAB)` opens the admin console next to an already-open dashboard, so the `storage`-event handler in `dashboard.html` and `admin.html` is exercised the way a real user would trigger it.
5. **Explicit screenshots only** — `capture("bugs/…")`, `capture("passes/…")` and `capture("ux/…")` are called at the moment a bug is demonstrated or a key requirement is verified. There is no automatic failure screenshot hook, so a test run does not create clutter.
6. **Build isolation** — all UI test classes carry `@Tag("ui")`. `pom.xml` sets Surefire `<excludedGroups>${ui.excludedGroups}</excludedGroups>` with default value `ui`, so the normal `mvn test` (M1/M3/M5 tests) does not start a browser. The Maven profile `ui-tests` sets `ui.excludedGroups=none`.

### 3.2 Verification techniques used

| Technique | Where it is used |
|---|---|
| Exact-message assertions from the spec | Every validation message (login, amount, target, transfer failure) is compared character-for-character with the edited spec |
| Equivalence classes on inputs | Client ID (valid, blank, wrong prefix, wrong length, wrong characters, unknown), password (too short, too long, special characters, boundaries 4 and 8), amount (empty, non-numeric, zero, negative, sub-cent, hex/scientific literals, minimum `$0.01`, above balance) |
| Boundary value analysis | Password length 3/4 and 8/9; Client ID length 7/8/9; transfer limit `$1,000.00` vs `$1,000.01`; `$1,000.00` single vs cumulative daily limit; withdrawal equal to balance vs balance + `$0.01`; deposit `$0.01` |
| State-dependent UI checks | All 4 states on the dashboard (badge text, colour, button enabled/disabled, direct API rejection) and all 4 states on the admin row (16 button states derived from the 20-cell matrix) |
| Transition testing through the UI | 6 valid transitions clicked in the admin table; 14 illegal state/event pairs invoked programmatically; audit log rows verified before/after |
| End-to-end user journeys | Login → transact → reload → logout; cross-tab Suspend / Appeal / Close / Verify; transfer visible to the recipient after re-login |
| Exploratory / manual checklist | Layout at desktop, tablet and mobile widths, visual inspection of badges and error states, stale-error behaviour, message clarity, destructive-action safety, accessibility attributes |

### 3.3 Oracle normalisations (cosmetic, not bugs)

| Normalisation | Reason |
|---|---|
| `normalizeMessage()` strips **one trailing full stop** before comparing transfer failure text | `app-state.js` ends the message with `($1,000.00).`; the spec quotes `($1,000.00)` without a final period. The extra period is cosmetic and not logged |
| `cssColor()` rewrites `rgba(r, g, b, 1)` to `rgb(r, g, b)` | Chrome reports opaque colours with an alpha channel; the expected values are the palette values from `styles.css` |

---

## 4. Requirement traceability (edited spec → tests)

| # | Spec rule (edited guidelines) | Expected behaviour | Automated tests | Result |
|---:|---|---|---|---|
| 1 | Page 1 — UI elements required: Client ID, Password/PIN, Role, Login button, Error/Notification label | All present, labelled, error label hidden before first submit | UI-L-01 | Pass |
| 2 | Client ID empty error: `Client ID cannot be blank.` | Banner and inline message, submission blocked | UI-L-02, UI-L-12 | Pass |
| 3 | Client ID: prefix `ACC-` + exactly 4 digits, total length 8. Format error: `Invalid format. Expected format: ACC-XXXX.` | Malformed, too short, too long and wrongly cased IDs rejected with the exact message | UI-L-03, UI-L-04 | Pass |
| 4 | Password length min 4: `Password must be at least 4 characters long.` | Empty and 1–3 character passwords rejected; 4-character PIN accepted | UI-L-06, UI-L-07 | Pass |
| 5 | Password length max 8: `Password cannot exceed 8 characters.` | 8 characters accepted; 9 characters rejected | UI-L-08, UI-L-09 | Pass |
| 6 | Password alphanumeric only: `Password must contain alphanumeric characters only.` | Passwords with symbols, spaces or hyphens rejected | UI-L-10 | Pass |
| 7 | Role must be selected: `Please select a user role.` | Submission without a role shows the exact error | UI-L-11, UI-L-12 | Pass |
| 8 | "Submitting empty fields or invalid formats must trigger visible error messages and prevent login" | Every invalid case stays on `login.html` with visible banner, inline error and invalid field class | UI-L-02 to UI-L-12 | Pass |
| 9 | "Role routing must correctly direct Clients to the Client Dashboard and Administrators to the Admin Dashboard." | Client login lands on `dashboard.html`; Administrator login lands on `admin.html` | UI-L-13, UI-L-14, UI-L-15 | Pass |
| 10 | Page 1 purpose: "authenticate and enter the system with appropriate role privileges" | Dashboard and admin pages require a matching session; a Client cannot open the Admin Console or another client's account | UI-S-01 to UI-S-05 | **Fail → UI-B01, UI-B02** |
| 11 | Page 2 — UI elements required: Account Summary Card (Client Name, Account Number, Current Balance, Status Label); Transaction Panel (Amount, Deposit, Withdraw, Transfer, Target Account); Notification Box | Summary card, status badge, three buttons, amount and target inputs, notification area all present and populated | UI-D-01 to UI-D-04, UI-L-13, UI-L-14 | Pass |
| 12 | Status label "dynamically styled as Green for Verified, Orange for Suspended, Red for Closed" | Computed colours: Verified `rgb(21, 128, 61)`, Suspended `rgb(194, 65, 12)`, Closed `rgb(185, 28, 28)` (Unverified grey, team colour) | UI-D-01 to UI-D-04, UI-E-02 to UI-E-05 | Pass |
| 13 | Verified: all buttons enabled | Deposit, Withdraw and Transfer enabled; all three actions succeed | UI-D-01, UI-D-15 to UI-D-18, UI-D-21 | Pass |
| 14 | Suspended: "Withdraw and Transfer buttons automatically disabled (disabled attribute), automated invocation must fail" | `disabled` attribute set on Withdraw and Transfer; Deposit stays enabled; direct API calls for withdraw and transfer fail with the spec messages and leave balances unchanged | UI-D-02, UI-D-05, UI-D-20, UI-L-14 | Pass |
| 15 | Closed: all transaction buttons disabled | Deposit, Withdraw and Transfer disabled; direct API calls rejected; status stays Closed | UI-D-03, UI-D-06 | Pass |
| 16 | Page 2 input validation: "Entering negative numbers, zero, or non-numeric characters must display inline input validation errors and prevent submission." | Empty → `Please enter an amount.`; non-numeric → `Amount must be a valid number.`; zero/negative → `Amount must be greater than $0.00.`; inline error + invalid field class + error notification + no balance change + no transaction | UI-D-08 to UI-D-14 | **4–5 pass; D-12, D-13, D-14 fail → UI-B03, UI-B04** |
| 17 | "Successful transactions instantly update balance displays and show success notifications." | Deposit, withdrawal and transfer update the balance in the same DOM, show the success message and record activity; values persist after reload | UI-D-15 to UI-D-18, UI-D-21, UI-D-28 to UI-D-30, UI-E-01, UI-E-06 | Pass |
| 18 | Page 4 — Transfers: "strict maximum transfer limit of $1,000.00 per transaction and per day"; invalid amount (`<= 0`, `> balance`, `> $1,000.00`) must fail with `Transfer failed: Check status, balance, or transfer limit ($1,000.00)` | Above-limit single transfer, cumulative daily limit, above-balance transfer, Closed/Unverified target, unknown target, same account all rejected with the specified message; limit and full-limit transfers accepted | UI-D-21 to UI-D-31 | Pass |
| 19 | Page 3 — UI elements required: Client Account Table (Account Number, Owner Name, Current Status); Action Buttons per row (Verify, Suspend/Violation, Close/AdminAction, Appeal/Reinstate); Activity / Audit Log pane | Table with 5 columns and 4 seeded accounts; 4 action buttons per row; audit log pane with the seeded Initialize entry | UI-A-01, UI-L-15 | Pass |
| 20 | Page 3 — "Admins must only be allowed to execute valid state transitions defined in the state diagram. Illegal transitions … must be blocked by the UI or backend." | Button matrix matches the 20-cell transition matrix (6 valid enabled, 14 blocked); clicking each valid button performs the transition and writes an OK audit row; all 14 illegal pairs are rejected with `Illegal transition: …` and audited as BLOCKED | UI-A-02 to UI-A-10, UI-A-13 | Pass |
| 21 | Page 3 — Real-time UI Refresh: "Clicking 'Suspend' must instantly update the corresponding account's status label in the table and immediately lock out that client's dashboard features." | Admin row changes to Suspended in the same DOM; an already-open dashboard in another tab switches to Suspended (orange), disables Withdraw and Transfer, keeps Deposit enabled and shows a warning notification; Appeal / Close / Verify behave the same way | UI-A-04, UI-E-02 to UI-E-05 | Pass |
| 22 | Page 3 — Admin actions available from the console (derived: reset seed data, logout, actor recorded in the audit log) | Reset restores accounts, buttons and audit log; logout clears the session; audit actor is `Admin (ACC-9001)` after admin login | UI-A-11 to UI-A-13, UI-E-01 | Pass |

---

## 5. Manual checklist (visual, responsive, exploratory)

Performed in Chrome against the same local server in addition to the automated suite. Measurements were taken with DevTools mobile emulation (`Emulation.setDeviceMetricsOverride`, `mobile=true`) from a temporary exploratory JUnit runner that reused `UiTestBase`; the runner was not tagged `ui`, produced no assertions for the official suite, and was deleted after the evidence was captured. Responsive screenshots are in `screenshots/ux/`.

| ID | Area | Check | Result | Evidence |
|---|---|---|---|---|
| MC-01 | Desktop layout | At 1440 × 900 (`innerWidth = scrollWidth = clientWidth`), none of the three pages has horizontal overflow: login 1440/1440/1440, dashboard 1440/1440/1440, admin 1440/1440/1440 | Pass | exploratory measurement |
| MC-02 | Tablet layout | At 768 × 1024 all three pages fit: 768/768/768 | Pass | exploratory measurement |
| MC-03 | Mobile layout — login | At 390 × 844 and 360 × 780 the login page fits (390/390/390 and 360/360/360); no element extends beyond the viewport; the form is full width and the Login button visible | Pass | `screenshots/ux/UX-08_mobile_390_login.png` |
| MC-04 | Mobile layout — dashboard and admin | At 390 × 844 the dashboard widens to 405 px (15 px overflow) and the admin console to 497 px (107 px overflow); at 360 × 780 the same 405 px / 497 px widths remain. The admin table is 522 px wide and its last columns and action buttons require sideways scrolling; the top bar title wraps onto up to 4 lines and the Logout button is clipped | **Issue → UX-08** | `screenshots/ux/UX-08_mobile_390_dashboard.png`, `screenshots/ux/UX-08_mobile_390_admin.png` |
| MC-05 | Visual — status badges | Verified badge green, Suspended orange, Closed red, Unverified grey on the dashboard and in the admin table; badge text and dot render correctly | Pass | `screenshots/passes/UI-D-02_suspended_dashboard.png`, `UI-D-03_closed_dashboard.png`, `UI-D-04_unverified_dashboard.png`, `UI-A-01_admin_table_and_audit_log.png` |
| MC-06 | Visual — error states | On first submit, invalid fields get a red border and the inline message; the banner repeats the first error; success and failure notifications use distinct green/red styles and the two live-refresh notifications use blue (info) and amber (warning) styles | Pass | bug/UX screenshots, `screenshots/passes/UI-E-02…E-05` |
| MC-07 | UX — stale errors | After a validation error, correcting the field leaves the old error message visible: login `ACC-12` → corrected to `ACC-1001` still shows `Invalid format. Expected format: ACC-XXXX.` in the banner and under the field; dashboard `abc` → corrected to `100` still shows `Amount must be a valid number.` inline and in the red notification | **Issue → UX-05** | `screenshots/ux/UX-05_stale_error_login.png`, `screenshots/ux/UX-05_stale_error_dashboard.png` |
| MC-08 | UX — message clarity | Withdrawing `9999` from a `$2,500.00` balance shows `Withdrawal failed: Insufficient funds, suspended/closed account, or invalid amount.` — three different causes in one message, so the user is not told which one applies | **Issue → UX-06** | `screenshots/ux/UX-06_ambiguous_withdraw_message.png` |
| MC-09 | UX — money format | Entering `1,000` as the amount shows `Amount must be a valid number.` and blocks the deposit; a thousands separator that users commonly type is rejected with a message that suggests a typing error | **Issue → UX-07** | `screenshots/ux/UX-07_comma_amount_rejected.png` |
| MC-10 | UX — destructive action | In the admin console, clicking **Reset Demo Data** immediately resets every account and wipes the audit log, with no confirmation dialog; the notification `Demo accounts and audit log have been reset to their initial states.` appears only afterwards | **Issue → UX-09** | `screenshots/ux/UX-09_reset_demo_without_confirmation.png` |
| MC-11 | Accessibility | Login error banner has `role="alert"` and `aria-live="polite"` (screen readers announce it). However, invalid inputs only receive the CSS class `invalid`: `aria-invalid` and `aria-describedby` are absent on the fields, so assistive technology is not told which field is wrong | **Partial → A11Y-01** | exploratory DOM inspection |
| MC-12 | Live refresh (visual) | With dashboard and admin console open in two tabs, Suspend / Appeal / Close / Verify in the admin tab updates the dashboard immediately: badge text and colour, button states and a warning/info notification appear without reloading | Pass | `screenshots/passes/UI-E-02_live_suspend_lockout.png` to `UI-E-05_live_verify_unlock.png` |

**Mobile measurements summary (CDP mobile emulation):**

| Page | 1440 × 900 | 768 × 1024 | 390 × 844 | 360 × 780 |
|---|---|---|---|---|
| `login.html` | fits (1440) | fits (768) | fits (390) | fits (360) |
| `dashboard.html?account=ACC-1001` | fits (1440) | fits (768) | **405 px → 15 px overflow** | **405 px → 45 px overflow** |
| `admin.html` | fits (1440) | fits (768) | **497 px → 107 px overflow** | **497 px → 137 px overflow** |

The edited specification does not state a mobile requirement, so `UX-08` is logged as an observation for the team to decide, not as a spec violation. `UX-07` (comma amounts) is likewise an ergonomics observation; the spec only requires that "non-numeric characters" be rejected.

---

## 6. Automated test cases and results

**Common preconditions:** before each test, `localStorage` and `sessionStorage` are cleared and the demo state is re-seeded on the next page load. Login-page tests start at `login.html`; dashboard tests open `dashboard.html` (or `dashboard.html?account=…` for other states); admin tests open `admin.html` unless stated. "Pass" means the actual behaviour matched the spec oracle; "**Fail → UI-Bxx**" means the page violated the oracle and the mismatch is logged.

### 6.1 Login page — `LoginUiTest` (`UI-L-01` to `UI-L-16`)

| ID | Precondition | Input / Steps | Expected (spec) | Actual | Pass/Fail |
|---|---|---|---|---|---|
| `UI-L-01` | Fresh session, `login.html` | Inspect the form | Client ID text field, Password/PIN password field, Role dropdown with Client and Administrator (plus placeholder), Login submit button, hidden error label; labels Client ID, Password / PIN, Role | All present as specified | Pass |
| `UI-L-02` | `login.html` | Client ID blank, password `1234`, role Client, Login | `Client ID cannot be blank.` in banner and inline; stays on login; field marked invalid | Matches | Pass |
| `UI-L-03` | `login.html` | Client ID `ACC1001`, `acc-1001`, `ACC-ABCD`, `ACC-100A`, `ACC_1001`, `ACC-1001!` | `Invalid format. Expected format: ACC-XXXX.` in banner and inline; stays on login; field marked invalid | Matches for all 6 IDs | Pass |
| `UI-L-04` | `login.html` | Client ID `ACC-100` (7 chars) and `ACC-10001` (9 chars) | `Invalid format. Expected format: ACC-XXXX.` | Matches for both lengths | Pass |
| `UI-L-05` | `login.html` | Client ID `  ACC-1001  `, password `1234`, role Client | Surrounding whitespace is trimmed; existing account logs in (assumption A8) | Redirected to dashboard, shows `ACC-1001` | Pass |
| `UI-L-06` | `login.html` | Passwords `` (blank), `1`, `123` with `ACC-1001` | `Password must be at least 4 characters long.` in banner and inline; field invalid | Matches for all 3 | Pass |
| `UI-L-07` | `login.html` | `ACC-1001` / `9081` (4 numeric characters) / Client | 4-character digit PIN accepted | Dashboard for `ACC-1001` | Pass |
| `UI-L-08` | `login.html` | `ACC-1001` / `A1b2C3d4` (8 alphanumeric characters) / Client | 8-character password accepted | Dashboard for `ACC-1001` | Pass |
| `UI-L-09` | `login.html` | `ACC-1001` / `A1b2C3d45` (9 characters) / Client | `Password cannot exceed 8 characters.` in banner and inline; field invalid | Matches | Pass |
| `UI-L-10` | `login.html` | Passwords `12#4`, `ab cd`, `abc!`, `1234-567`, `pa ss` | `Password must contain alphanumeric characters only.` in banner and inline | Matches for all 5 | Pass |
| `UI-L-11` | `login.html` | `ACC-1001` / `1234` / role not selected | `Please select a user role.` in banner and inline; role marked invalid | Matches | Pass |
| `UI-L-12` | `login.html` | Submit completely empty form | Inline errors: `Client ID cannot be blank.`, `Password must be at least 4 characters long.`, `Please select a user role.`; banner shows the first error (Client ID); all three fields invalid | Matches | Pass |
| `UI-L-13` | `login.html` | `ACC-1001` / `1234` / Client | Routes to `dashboard.html`; Hamzah Elleithy, `ACC-1001`, `$2,500.00`, Verified | Matches; screenshot `passes/UI-L-13_client_login_verified_dashboard.png` | Pass |
| `UI-L-14` | `login.html` | `ACC-1002` / `1234` / Client | Routes to `dashboard.html`; Sara Mansour, `$850.00`, Suspended; Deposit enabled, Withdraw and Transfer disabled | Matches | Pass |
| `UI-L-15` | `login.html` | `ACC-9001` / `1234` / Administrator | Routes to `admin.html`; top bar shows `Admin (ACC-9001)`; table lists the 4 demo accounts | Matches; screenshot `passes/UI-L-15_admin_console.png` | Pass |
| `UI-L-16` | `login.html` | `ACC-9999` / `1234` / Client | Stays on login with a visible "Account not found" error; inline message mirrors the banner (exact wording not fixed by the spec) | Banner: `Account not found. Try ACC-1001, ACC-1002, ACC-1003, or ACC-1004.`; inline identical | Pass |

### 6.2 Client Dashboard — `DashboardUiTest` (`UI-D-01` to `UI-D-31`)

#### State-dependent summary, colours and buttons (`UI-D-01` to `UI-D-07`)

| ID | Precondition | Input / Steps | Expected (spec) | Actual | Pass/Fail |
|---|---|---|---|---|---|
| `UI-D-01` | Dashboard `ACC-1001` | Inspect summary and buttons | Hamzah Elleithy, `ACC-1001`, `$2,500.00`; badge `Verified` with class `status-verified` and green colour `rgb(21, 128, 61)`; Deposit, Withdraw, Transfer enabled with their labels; amount and target inputs present | Matches | Pass |
| `UI-D-02` | Dashboard `ACC-1002` | Inspect summary and buttons | Sara Mansour, `$850.00`; badge `Suspended` orange `rgb(194, 65, 12)`; Deposit enabled, Withdraw and Transfer disabled | Matches; screenshot `passes/UI-D-02_suspended_dashboard.png` | Pass |
| `UI-D-03` | Dashboard `ACC-1003` | Inspect summary and buttons | Omar Hassan, `$0.00`; badge `Closed` red `rgb(185, 28, 28)`; all three buttons disabled | Matches; screenshot `passes/UI-D-03_closed_dashboard.png` | Pass |
| `UI-D-04` | Dashboard `ACC-1004` | Inspect summary and buttons | Lina Farouk, `$0.00`; badge `Unverified` grey `rgb(71, 85, 105)` (team colour); all three buttons disabled (derived, assumption A11) | Matches; screenshot `passes/UI-D-04_unverified_dashboard.png` | Pass |
| `UI-D-05` | Dashboard `ACC-1002` | Call `BankApp.processWithdrawal('ACC-1002', 50)` and `processTransfer('ACC-1002', 'ACC-1001', 50)` | Both fail with the specified error messages; balances stay `$850.00` and `$2,500.00`; status stays Suspended | Matches: withdrawal message and transfer failure message returned | Pass |
| `UI-D-06` | Dashboard `ACC-1003` | Call `processDeposit`, `processWithdrawal`, `processTransfer` on `ACC-1003` | All fail; Deposit message `Deposit failed: Invalid amount or account closed.`; no balance change; status stays Closed | Matches; balances `$0.00` and `$2,500.00` | Pass |
| `UI-D-07` | Dashboard `ACC-1004` | Call `processDeposit`, `processWithdrawal`, `processTransfer` on `ACC-1004` | All fail; no balance change; status stays Unverified | Matches | Pass |

#### Amount input validation (`UI-D-08` to `UI-D-14`)

| ID | Precondition | Input / Steps | Expected (spec) | Actual | Pass/Fail |
|---|---|---|---|---|---|
| `UI-D-08` | Dashboard `ACC-1001` | Leave amount empty, click Deposit | Inline `Please enter an amount.`; amount field invalid; error notification with same text; balance `$2,500.00`; no new transaction | Matches | Pass |
| `UI-D-09` | Dashboard `ACC-1001` | Amount `abc`, click Deposit | Inline `Amount must be a valid number.`; field invalid; error notification; balance unchanged; no transaction | Matches | Pass |
| `UI-D-10` | Dashboard `ACC-1001` | Amount `0`, click Deposit | Inline `Amount must be greater than $0.00.`; field invalid; error notification; balance unchanged | Matches | Pass |
| `UI-D-11` | Dashboard `ACC-1001` | Amount `-50`, click Withdraw | Inline `Amount must be greater than $0.00.`; field invalid; error notification; balance unchanged | Matches | Pass |
| `UI-D-12` | Dashboard `ACC-1001` | Amount `0.001`, click Deposit | Rounds to `$0.00`, so it must be rejected as zero: inline `Amount must be greater than $0.00.`, balance unchanged, no transaction | **No inline error; notification `Deposit successful: $0.00 added to ACC-1001.`; a `$0.00` Deposit appears in Recent Activity** | **Fail → UI-B03** |
| `UI-D-13` | Dashboard `ACC-1001` | Amount `0x64`, click Deposit | Non-numeric characters → inline `Amount must be a valid number.`; balance unchanged | **Accepted as `$100.00`; balance `$2,600.00`; notification `Deposit successful: $100.00 added to ACC-1001.`** | **Fail → UI-B04** |
| `UI-D-14` | Dashboard `ACC-1001` | Amount `1e2`, click Deposit | Non-numeric characters → inline `Amount must be a valid number.`; balance unchanged | **Accepted as `$100.00`; balance `$2,600.00`; notification `Deposit successful: $100.00 added to ACC-1001.`** | **Fail → UI-B04** |

#### Deposit and withdrawal behaviour (`UI-D-15` to `UI-D-20`)

| ID | Precondition | Input / Steps | Expected (spec) | Actual | Pass/Fail |
|---|---|---|---|---|---|
| `UI-D-15` | Dashboard `ACC-1001` | Amount `150.00`, click Deposit; then reload | Notification `Deposit successful: $150.00 added to ACC-1001.`; balance `$2,650.00`; input cleared; no inline error; activity Deposit / `$150.00` / Client deposit; persists after reload | Matches | Pass |
| `UI-D-16` | Dashboard `ACC-1001` | Amount `0.01`, click Deposit | Minimum positive deposit accepted: notification `$0.01` added; balance `$2,500.01` | Matches | Pass |
| `UI-D-17` | Dashboard `ACC-1001` | Amount `200.50`, click Withdraw | Notification `Withdrawal successful: $200.50 withdrawn from ACC-1001.`; balance `$2,299.50`; input cleared; activity Withdrawal / `$200.50` | Matches | Pass |
| `UI-D-18` | Dashboard `ACC-1001` | Amount `2500.00`, click Withdraw | Withdrawal equal to the full balance accepted; notification; balance `$0.00`; activity row `$2,500.00` | Matches | Pass |
| `UI-D-19` | Dashboard `ACC-1001` | Amount `2500.01`, click Withdraw | Rejected: notification `Withdrawal failed: Insufficient funds, suspended/closed account, or invalid amount.` with error style; balance `$2,500.00`; no transaction | Matches | Pass |
| `UI-D-20` | Dashboard `ACC-1002` (Suspended) | Amount `100.00`, click Deposit | Allowed: notification `Deposit successful: $100.00 added to ACC-1002.`; balance `$950.00`; Deposit still enabled, Withdraw and Transfer still disabled | Matches | Pass |

#### Transfer behaviour (`UI-D-21` to `UI-D-31`)

| ID | Precondition | Input / Steps | Expected (spec) | Actual | Pass/Fail |
|---|---|---|---|---|---|
| `UI-D-21` | Dashboard `ACC-1001` | Amount `200.00`, target `ACC-1002`, click Transfer; open `ACC-1002` | Notification `Transfer successful: $200.00 sent to ACC-1002.`; source `$2,300.00`; usage `$200.00 / $1,000.00`; inputs cleared; source activity Transfer Out / `$200.00` / To ACC-1002; target balance `$1,050.00` with Transfer In / `$200.00` / From ACC-1001 | Matches | Pass |
| `UI-D-22` | Dashboard `ACC-1001` | Amount `100.00`, blank target, click Transfer | Inline `Please enter a target account number.`; target field invalid; error notification; balance and usage unchanged; no transaction | Matches | Pass |
| `UI-D-23` | Dashboard `ACC-1001` | Amount `100.00`, target `ACC-9999`, click Transfer | Notification `Transfer failed: Account not found.`; balance and usage unchanged; no transaction | Matches | Pass |
| `UI-D-24` | Dashboard `ACC-1001` | Amount `100.00`, target `ACC-1001` (own account) | Notification `Transfer failed: Cannot transfer to the same account.`; balance and usage unchanged | Matches | Pass |
| `UI-D-25` | Dashboard `ACC-1001` | Amount `100.00`, target `ACC-1003` (Closed) | `Transfer failed: Check status, balance, or transfer limit ($1,000.00)` with error style; source unchanged; usage `$0.00`; target stays Closed with `$0.00` | Matches (one trailing period normalised) | Pass |
| `UI-D-26` | Dashboard `ACC-1001` | Amount `100.00`, target `ACC-1004` (Unverified) | Transfer rejected with the spec failure message; balances and usage unchanged (derived, assumption A11) | Matches | Pass |
| `UI-D-27` | Dashboard `ACC-1001` | Amount `1000.01`, target `ACC-1002` | Above the `$1,000.00` per-transaction limit: spec failure message; balance and usage unchanged; no transaction | Matches | Pass |
| `UI-D-28` | Dashboard `ACC-1001` | Amount `1000.00`, target `ACC-1002` | Exactly at the limit accepted: notification `Transfer successful: $1,000.00 sent to ACC-1002.`; source `$1,500.00`; usage `$1,000.00 / $1,000.00`; target balance `$1,850.00` | Matches | Pass |
| `UI-D-29` | Dashboard `ACC-1001` | Transfer `600.00` to `ACC-1002`; reload; transfer `500.00` to `ACC-1002` | First succeeds: balance `$1,900.00`, usage `$600.00 / $1,000.00`; usage survives reload; second is rejected with the spec failure message; balance stays `$1,900.00`; usage stays `$600.00` | Matches | Pass |
| `UI-D-30` | Dashboard `ACC-1001` | Transfer `600.00`, then `400.00` to `ACC-1002` | Both accepted; balance after them `$1,500.00`; usage `$1,000.00 / $1,000.00` | Matches | Pass |
| `UI-D-31` | Dashboard `ACC-1001` | Withdraw `2000.00` (balance `$500.00`), then transfer `600.00` to `ACC-1002` | Transfer above available balance (but within the limit) rejected with the spec failure message; balance stays `$500.00`; failed transfer does not consume the daily limit (`$0.00 / $1,000.00`) | Matches | Pass |

### 6.3 Admin Console — `AdminUiTest` (`UI-A-01` to `UI-A-13`)

| ID | Precondition | Input / Steps | Expected (spec) | Actual | Pass/Fail |
|---|---|---|---|---|---|
| `UI-A-01` | Fresh session, `admin.html` | Inspect table, buttons and audit log | Columns Account Number, Owner, Balance, Status, Lifecycle Actions; 4 rows `ACC-1001` to `ACC-1004` with owners, balances and correct badges; 4 action buttons per row; audit log shows the seeded `SYSTEM` / `Initialize` / `OK` entry | Matches; screenshot `passes/UI-A-01_admin_table_and_audit_log.png` | Pass |
| `UI-A-02` | `admin.html` | Inspect all 16 action-button states | Unverified: Verify and Reject / Close enabled, Suspend and Appeal disabled; Verified: Suspend and Close enabled; Suspended: Close and Appeal enabled; Closed: all disabled. Labels: Verify, Suspend, Reject / Close, Close, Appeal / Reinstate | Matches | Pass |
| `UI-A-03` | `admin.html` | Click Verify on `ACC-1004` | Row badge becomes Verified; notification `ACC-1004 updated: Unverified → Verified (AdminVerify).`; buttons update; audit row `ACC-1004` / `AdminVerify` / `Unverified -> Verified` / `Administrator` / `OK` | Matches | Pass |
| `UI-A-04` | `admin.html` | Click Suspend on `ACC-1001` | Same-DOM update (no reload): badge Suspended; notification `ACC-1001 updated: Verified → Suspended (Violation).`; buttons update; audit row `Violation` / `Verified -> Suspended` / `Administrator` / `OK` | Matches; screenshot `passes/UI-A-04_admin_suspend_immediate_refresh.png` | Pass |
| `UI-A-05` | `admin.html` | Click Close on `ACC-1001` | Badge Closed; notification `ACC-1001 updated: Verified → Closed (AdminClose).`; every action disabled; audit `AdminClose` / `Verified -> Closed` / `OK` | Matches | Pass |
| `UI-A-06` | `admin.html` | Click Reject / Close on `ACC-1004` | Badge Closed; notification `ACC-1004 updated: Unverified → Closed (AdminReject).`; every action disabled; audit `AdminReject` / `Unverified -> Closed` / `OK` | Matches | Pass |
| `UI-A-07` | `admin.html` | Click Appeal / Reinstate on `ACC-1002` | Badge Verified; notification `ACC-1002 updated: Suspended → Verified (Appeal).`; buttons update; audit `Appeal` / `Suspended -> Verified` / `OK` | Matches | Pass |
| `UI-A-08` | `admin.html` | Click Close on `ACC-1002` | Badge Closed; notification `ACC-1002 updated: Suspended → Closed (AdminClose).`; every action disabled; audit `AdminClose` / `Suspended -> Closed` / `OK` | Matches | Pass |
| `UI-A-09` | `admin.html` | Call `transitionAccountStatus(account, event, 'Administrator')` for all 14 illegal pairs: Unverified × {AdminClose, Violation, Appeal}; Verified × {AdminVerify, AdminReject, Appeal}; Suspended × {AdminVerify, AdminReject, Violation}; Closed × {AdminVerify, AdminReject, Violation, AdminClose, Appeal} | Every call returns `ok = false` with a message starting `Illegal transition:`; status unchanged; visible badges unchanged | Matches for all 14 pairs | Pass |
| `UI-A-10` | `admin.html` | Call Appeal on Closed `ACC-1003`, then reload | Rejected with `Illegal transition: Cannot perform "Appeal" when account is Closed.`; status stays Closed; audit row `ACC-1003` / `Appeal` / `Closed -> BLOCKED (illegal transition)` / `Administrator` / `BLOCKED` | Matches | Pass |
| `UI-A-11` | `admin.html` | Suspend `ACC-1001` (audit rows = 2), then click Reset Demo Data | Notification `Demo accounts and audit log have been reset to their initial states.` (info style); `ACC-1001` Verified again; audit log back to the single `Initialize` row; buttons and `$2,500.00` balance restored | Matches | Pass |
| `UI-A-12` | `login.html` | Log in `ACC-9001` / `1234` / Administrator, then click Logout | Top bar `Admin (ACC-9001)`; logout returns to `login.html` and clears the session (`getSession()` is null) | Matches | Pass |
| `UI-A-13` | `login.html` | Log in as Administrator, click Suspend on `ACC-1001` | Audit row `ACC-1001` / `Violation` / `Verified -> Suspended` / actor `Admin (ACC-9001)` / `OK`; timestamp present | Matches | Pass |

### 6.4 Role and access control — `AccessControlUiTest` (`UI-S-01` to `UI-S-05`)

These tests are **derived** from the Page 1 purpose clause ("Allows users or administrators to authenticate and enter the system with appropriate role privileges") and the role-routing acceptance criterion. Every test in this class fails on the current pages and maps to `UI-B01` or `UI-B02`. Details and screenshots are in [UI_Bug_List.md](UI_Bug_List.md).

| ID | Precondition | Input / Steps | Expected (derived from spec) | Actual | Pass/Fail |
|---|---|---|---|---|---|
| `UI-S-01` | Fresh session (storage cleared, nobody logged in) | Open `admin.html` directly | Redirect to `login.html`; admin data not shown | `admin.html` loads: 4 account rows displayed, Suspend for `ACC-1001` enabled | **Fail → UI-B01** |
| `UI-S-02` | Fresh session (nobody logged in) | Open `dashboard.html` directly | Redirect to `login.html` | Dashboard loads as Hamzah Elleithy, `ACC-1001`, `Verified`, `$2,500.00`, Deposit enabled | **Fail → UI-B01** |
| `UI-S-03` | Logged in as Client `ACC-1002` on the dashboard | Click the top-bar **Admin Console** link | Client cannot open the Administrator Console | `admin.html` opens with 4 account rows | **Fail → UI-B01** |
| `UI-S-04` | `login.html` | `ACC-1001` / `1234` / role **Administrator**, Login | Client account `ACC-1001` is not granted Administrator privileges; stays on login (or is refused) | `admin.html` opens with top bar `Admin (ACC-1001)` | **Fail → UI-B01** |
| `UI-S-05` | Logged in as Client `ACC-1002` on the dashboard (shows `ACC-1002`) | Navigate to `dashboard.html?account=ACC-1001` | A signed-in client sees only their own account (`ACC-1002`) | Shows `ACC-1001`, Hamzah Elleithy, `$2,500.00`, Deposit enabled | **Fail → UI-B02** |

### 6.5 End-to-end and real-time refresh — `EndToEndUiTest` (`UI-E-01` to `UI-E-06`)

| ID | Precondition | Input / Steps | Expected (spec) | Actual | Pass/Fail |
|---|---|---|---|---|---|
| `UI-E-01` | Fresh session, `login.html` | Log in `ACC-1001` / `1234` / Client → deposit `50.25` → reload → logout | Dashboard `$2,500.00`; notification `Deposit successful: $50.25 added to ACC-1001.`; balance `$2,550.25`; after reload balance and activity `$50.25` persist; logout returns to `login.html` with session cleared | Matches | Pass |
| `UI-E-02` | Tab 1: `ACC-1001` dashboard open (Verified, all buttons enabled). Tab 2: log in `ACC-9001` as Administrator | In Tab 2 click Suspend on `ACC-1001`; switch to Tab 1 without reloading | Tab 2 row becomes Suspended and notification shows; Tab 1 badge becomes Suspended (orange `rgb(194, 65, 12)`), Withdraw and Transfer disabled, Deposit enabled, balance `$2,500.00`, notification `Account status updated by Administrator: Suspended.` with warning style | Matches; screenshot `passes/UI-E-02_live_suspend_lockout.png` | Pass |
| `UI-E-03` | Same two-tab setup | In Tab 2 Suspend `ACC-1001`, then click Appeal / Reinstate; switch to Tab 1 | Tab 1 badge returns to Verified (green `rgb(21, 128, 61)`), all three buttons enabled, notification `Account status updated by Administrator: Verified.` with info style | Matches; screenshot `passes/UI-E-03_live_appeal_unlock.png` | Pass |
| `UI-E-04` | Same two-tab setup | In Tab 2 click Close on `ACC-1001`; switch to Tab 1 | Tab 1 badge Closed (red `rgb(185, 28, 28)`), all three buttons disabled, notification `Account status updated by Administrator: Closed.` with warning style | Matches; screenshot `passes/UI-E-04_live_close_lockout.png` | Pass |
| `UI-E-05` | Tab 1: `ACC-1004` dashboard open (Unverified, all buttons disabled). Tab 2: Administrator | In Tab 2 click Verify on `ACC-1004`; switch to Tab 1 | Tab 1 badge Verified, all three buttons enabled, notification `Account status updated by Administrator: Verified.` | Matches; screenshot `passes/UI-E-05_live_verify_unlock.png` | Pass |
| `UI-E-06` | Fresh session, `login.html` | Log in `ACC-1001` Client → transfer `125.00` to `ACC-1002` → logout → log in `ACC-1002` Client | Transfer succeeds (`$2,375.00` source balance); after re-login as `ACC-1002`: account `ACC-1002`, balance `$975.00` (`$850.00 + $125.00`), activity Transfer In / `$125.00` / From ACC-1001 | Matches; screenshot `passes/UI-E-06_recipient_after_transfer.png` | Pass |

---

## 7. Execution log

**Command (repository root, PowerShell):**

```powershell
mvn -B -Pui-tests "-Dtest=*UiTest" test
```

**Result — final run, 25 Dec 2026, 20:03 (UTC+2):**

| Test class | Tests | Pass | Fail (intentional) | Time | Findings |
|---|---:|---:|---:|---:|---|
| `ui.LoginUiTest` | 16 | 16 | 0 | 8.72 s | – |
| `ui.DashboardUiTest` | 31 | 28 | 3 | 9.97 s | UI-D-12 → UI-B03; UI-D-13, UI-D-14 → UI-B04 |
| `ui.AdminUiTest` | 13 | 13 | 0 | 6.27 s | – |
| `ui.AccessControlUiTest` | 5 | 0 | 5 | 8.40 s | UI-S-01 to UI-S-04 → UI-B01; UI-S-05 → UI-B02 |
| `ui.EndToEndUiTest` | 6 | 6 | 0 | 6.90 s | – |
| **Total** | **71** | **63** | **8** | **44.00 s** (whole Maven run) | 4 bugs |

Surefire summary line: `Tests run: 71, Failures: 8, Errors: 0, Skipped: 0`. The Maven build ends with `BUILD FAILURE` **because of the 8 intentional failures** — each one demonstrates a logged bug; there are no errors and no skipped tests. This final run was made after the last code cleanup (removal of the automatic failure-screenshot hook and the temporary exploratory runner) and matches the earlier run (47.68 s); the bug screenshots were regenerated identically.

**Failing assertions recorded by Surefire** (each test class gets its own free port, shown here as `<port>`):

| Test | Surefire failure message |
|---|---|
| `uiS01_adminPageLoadsWithoutLogin` | `admin.html must require an authenticated Administrator and redirect to login.html. Actual: URL=http://127.0.0.1:<port>/admin.html, account rows displayed=4, Suspend button enabled=true ==> expected: <true> but was: <false>` |
| `uiS02_dashboardLoadsWithoutLogin` | `dashboard.html must require login and redirect to login.html. Actual: URL=http://127.0.0.1:<port>/dashboard.html, owner=Hamzah Elleithy, account=ACC-1001, balance=$2,500.00, deposit enabled=true ==> expected: <true> but was: <false>` |
| `uiS03_clientCanOpenAdminConsoleFromDashboard` | `A Client must not be able to open the Administrator Console from the dashboard. Actual: URL=http://127.0.0.1:<port>/admin.html, admin account rows displayed=4 ==> expected: <false> but was: <true>` |
| `uiS04_clientAccountGainsAdminPrivilegesBySelectingRole` | `A client account (ACC-1001) must not gain Administrator privileges just by selecting the Administrator role. Actual: URL=http://127.0.0.1:<port>/admin.html, topbar=Admin (ACC-1001) ==> expected: <true> but was: <false>` |
| `uiS05_queryParameterOverridesLoggedInClientAccount` | `A signed-in client must only see their own account (ACC-1002). Actual: showing account ACC-1001 (Hamzah Elleithy), deposit button enabled=true ==> expected: <ACC-1002> but was: <ACC-1001>` |
| `uiD12_subCentAmountIsRejectedAsZero` | `0.001 rounds to $0.00, so it must be rejected as a zero amount ==> expected: <Amount must be greater than $0.00.> but was: <>` (the inline error element is empty) |
| `uiD13_hexLiteralAmountIsRejected` | `'0x64' must not be accepted as an amount ==> expected: <Amount must be a valid number.> but was: <>` |
| `uiD14_scientificNotationAmountIsRejected` | `'1e2' must not be accepted as an amount ==> expected: <Amount must be a valid number.> but was: <>` |

**Notes on the run:**

- Selenium Manager located and launched the matching ChromeDriver automatically; no driver path is configured anywhere.
- Chrome 159 is newer than the CDP version bundled with Selenium 4.33.0, so Selenium logs `WARNING: Unable to find CDP implementation matching 159` when a session starts. The warning is harmless — the tests drive the page through standard WebDriver commands and two DevTools viewport calls done during the exploratory checks.
- The first UI test run in a fresh environment needs internet access once so Maven Central can download Selenium 4.33.0 and Selenium Manager can fetch the driver.

### Evidence inventory

| Folder | Files | Content |
|---|---|---|
| `screenshots/bugs/` | 9 PNG | `UI-B01` × 4 (admin without login, dashboard without login, client opens admin console, client ID as admin), `UI-B02` × 2 (before / after `?account=` override), `UI-B03` × 1 (sub-cent deposit), `UI-B04` × 2 (hex and scientific amounts) |
| `screenshots/passes/` | 12 PNG | `UI-L-13`, `UI-L-15`, `UI-D-02`, `UI-D-03`, `UI-D-04`, `UI-A-01`, `UI-A-04`, `UI-E-02`, `UI-E-03`, `UI-E-04`, `UI-E-05`, `UI-E-06` |
| `screenshots/ux/` | 8 PNG | `UX-05` × 2, `UX-06`, `UX-07`, `UX-08` × 3 (login, dashboard, admin at 390 × 844), `UX-09` |

---

## 8. How to run the UI tests

### 8.1 In IntelliJ IDEA (recommended, same as lab work)

1. Open the repository root folder in IntelliJ and let it import the Maven project (`pom.xml`). Use a JDK 17 or newer (the suite was run on JDK 25).
2. In the **Project** tool window go to `src/test/java/ui`. The five test classes are `LoginUiTest`, `DashboardUiTest`, `AdminUiTest`, `AccessControlUiTest` and `EndToEndUiTest`.
3. **Right-click** a class (for example `LoginUiTest`) and choose **Run 'LoginUiTest'**, or right-click the `ui` package and choose **Run Tests in 'ui'** to run all 71. The gutter icons next to each test and the class name work the same way.
4. No Run configuration setup is needed: IntelliJ uses the project's test classpath, which already includes Selenium and JUnit 5 from `pom.xml`. Google Chrome must be installed; Selenium Manager downloads the driver automatically on the first run.
5. IntelliJ's Maven `test` lifecycle still skips the UI suite because of the `ui` tag; run the tests directly as above, or use the Maven command below.

### 8.2 From the command line

```powershell
# all 71 UI tests (profile opens the "ui" tag)
mvn -B -Pui-tests "-Dtest=*UiTest" test

# one class
mvn -B -Pui-tests -Dtest=LoginUiTest test

# one test method
mvn -B -Pui-tests "-Dtest=DashboardUiTest#uiD21_validTransferUpdatesBothAccounts" test

# normal project build: UI tests are excluded by the "ui" tag
mvn test
```

On macOS/Linux use single quotes around `-Dtest='*UiTest'`. The UI tests take about 48 seconds. Failing runs list the same 8 intentional failures described in section 7; a green run of `DashboardUiTest` or `AccessControlUiTest` would mean the corresponding bugs were fixed (then update the bug list and the test expectations).

### 8.3 Requirements

- JDK 17+, Maven 3.9+ (or IntelliJ's bundled Maven), internet access for the first dependency download
- Google Chrome installed in the default location (Selenium Manager resolves ChromeDriver)
- Ports: one free loopback port per test class (assigned by the operating system)

---

## 9. Assumptions and limitations

All M4 assumptions are also recorded in the shared file [`deliverables/report/Assumptions_and_Open_Questions.md`](../report/Assumptions_and_Open_Questions.md) (Q10–Q12, A7–A13).

| # | Topic | Assumption / limitation |
|---|---|---|
| 1 | Nature of the app | The pages are a standalone client-side demo (`localStorage`, no backend). A Client login checks only that the ID exists in the seeded accounts; any password meeting the format rules is accepted (the demo box even says "any valid 4–8 alphanumeric password"). Password correctness is therefore **not tested** (A7) |
| 2 | Role and access control | The spec says the login page lets users "authenticate and enter the system with appropriate role privileges". Tests therefore expect `dashboard.html` and `admin.html` to require a matching session, and the dashboard to show only the signed-in client's account. The current pages have no guard — logged as `UI-B01` and `UI-B02` (A12, Q10) |
| 3 | Sub-cent amounts | Amounts are currency values with two decimals. `0.001` is accepted by `Number()` before rounding and becomes `$0.00`, which the spec requires to be rejected ("zero … must display inline input validation errors and prevent submission"). Logged as `UI-B03` (Q11) |
| 4 | Numeric literal formats | A money field should accept plain decimal digits. JavaScript's `Number()` also accepts `0x64` (hexadecimal) and `1e2` (scientific notation); both are treated as non-numeric characters for a money field and logged as `UI-B04` (Q11) |
| 5 | Whitespace | Surrounding spaces in Client ID, amount and target account are trimmed and accepted (observed; `UI-L-05`) (A8) |
| 6 | Error precedence | When several rules fail at once, the spec-table order is used: Client ID → password → role; within the password rule, length (too short, then too long) before alphanumeric-only. Banner shows the first error in that order, every failing field shows its own inline error (Q12, Q8) |
| 7 | Client ID case | Prefix `ACC-` is case-sensitive; `acc-1001` is rejected (Q7) |
| 8 | Status colours | Oracle values are the computed colours from `pages/styles.css`: Verified green `rgb(21, 128, 61)`, Suspended orange `rgb(194, 65, 12)`, Closed red `rgb(185, 28, 28)`. The spec does not name a colour for Unverified; the app uses grey `rgb(71, 85, 105)` and the test asserts that team colour (A9) |
| 9 | Suspended accounts | Deposit remains allowed; only Withdraw and Transfer are disabled (edited spec, Page 2) (A10) |
| 10 | Unverified accounts | Cannot deposit, withdraw, transfer or receive transfers; all buttons disabled (derived from "Unverified: No deposits or withdrawals permitted" and the state descriptions) (A11) |
| 11 | "Automated invocation must fail" | Interpreted as: calling the page's own JavaScript action (`BankApp.processWithdrawal`, `processTransfer`, `processDeposit`) for a disallowed state must return a failure with the specified message and leave data unchanged, not only disable the button (`UI-D-05` to `UI-D-07`) |
| 12 | Transfer failure message | `app-state.js` ends the message with `($1,000.00).` — one trailing full stop more than the spec quote. `normalizeMessage()` strips one trailing period before comparing; not logged as a bug (A13) |
| 13 | Daily limit day boundary | `getTodayKey()` uses `new Date().toISOString().slice(0, 10)`, i.e. the **UTC date**, so the "daily" counter resets at 00:00 UTC (02:00 in Cairo in winter, 03:00 in summer), not at local midnight. The tests verify the limit and its persistence across reloads within one day but cannot cross midnight without a controllable clock; recorded as a code-review note for the team instead |
| 14 | Transfer daily limit scope | The `$1,000.00` per-day counter is tracked per source account and only consumed by successful transfers (verified in `UI-D-29` to `UI-D-31`) |
| 15 | Timing and waits | Tests use explicit `WebDriverWait` (5 s) on observable conditions; no fixed sleeps. Because the app updates synchronously on user events, all tests complete in a few seconds each |
| 16 | Browser coverage | Only Google Chrome 159 (desktop engine, headless) was automated. Mobile checks used Chrome DevTools device emulation, not a real device; no Firefox/Edge/Safari run and no pixel-level visual regression |
| 17 | Accessibility | Only a spot check of error-related ARIA attributes was made (`A11Y-01`); no screen-reader or automated accessibility audit (e.g. axe) was run |
| 18 | Manual checklist reproducibility | Responsive measurements came from a temporary exploratory runner that reused `UiTestBase`; it was removed from the repository after the screenshots and numbers were recorded, so those checks are documented here and in the bug list rather than asserted in the 71-test suite |
| 19 | Intentionally red tests | `DashboardUiTest` (3 tests) and `AccessControlUiTest` (all 5) fail until `UI-B01` to `UI-B04` are fixed. This is deliberate, so a full UI run always reports 8 failures on the current pages |

---

## 10. Artifacts

| Artifact | Path |
|---|---|
| This report | `deliverables/section-c-ui-testing/Section_C_UI_Testing_Report.md` |
| UI bug list (bullet format, screenshots, UX observations) | `deliverables/section-c-ui-testing/UI_Bug_List.md` |
| Section C slides | `deliverables/presentation/Section C - UI Testing.pptx` |
| Test infrastructure | `src/test/java/ui/PagesServer.java`, `src/test/java/ui/UiTestBase.java` |
| Login tests | `src/test/java/ui/LoginUiTest.java` |
| Dashboard tests | `src/test/java/ui/DashboardUiTest.java` |
| Admin tests | `src/test/java/ui/AdminUiTest.java` |
| Access-control tests | `src/test/java/ui/AccessControlUiTest.java` |
| End-to-end tests | `src/test/java/ui/EndToEndUiTest.java` |
| Screenshots | `deliverables/section-c-ui-testing/screenshots/{bugs,passes,ux}/` |
| Maven changes | `pom.xml` — Selenium 4.33.0 test dependency, Surefire `excludedGroups`, profile `ui-tests` |
| Shared assumptions | `deliverables/report/Assumptions_and_Open_Questions.md` — Q10–Q12, A7–A13 |
