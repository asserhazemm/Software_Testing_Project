# Section C — UI Bug List (Member 4)

**Format:** bullet list with notes and screenshots (per the project artifacts table: "UI Bug List — Bullet Format — Contains screenshots and notes on UI issues").
**Oracle:** edited GUI specification, `Software_Testing_Term_Project_Guidelines_Fall_2026.pdf`, Sections 2–4.
**Test run:** 71 UI tests — 63 pass, 8 fail on purpose; each of the 8 failing tests maps to one of the 4 bugs below. Full tables: [Section_C_UI_Testing_Report.md](Section_C_UI_Testing_Report.md).
**Screenshots:** `screenshots/bugs/` (bug evidence), `screenshots/passes/` (verified states), `screenshots/ux/` (manual/exploratory evidence).

| ID | Severity | Page | Summary | Failing tests |
|---|---|---|---|---|
| `UI-B01` | High | login, dashboard, admin | No login or role gate: pages open without logging in, a Client can open the Admin Console, and any client ID can take the Administrator role | UI-S-01, UI-S-02, UI-S-03, UI-S-04 |
| `UI-B02` | High | dashboard | `?account=` query parameter overrides the signed-in client's account, exposing another client's account | UI-S-05 |
| `UI-B03` | Medium | dashboard | Sub-cent amount `0.001` accepted as a `$0.00` deposit and recorded in Recent Activity | UI-D-12 |
| `UI-B04` | Low | dashboard | Non-decimal number literals `0x64` and `1e2` accepted as `$100.00` deposits | UI-D-13, UI-D-14 |

---

## Bug entries

### UI-B01 — No login/role gate: pages open without signing in, a Client can open the Admin Console, and any client ID can take the Administrator role

- **Severity:** High
- **Area:** Role routing and access control — `pages/login.html`, `pages/dashboard.html`, `pages/admin.html`
- **Spec rule:** Edited spec, Section 2, Page 1 — Purpose: the login page "Allows users or administrators to authenticate and enter the system with appropriate role privileges." Acceptance criteria: "Role routing must correctly direct Clients to the Client Dashboard and Administrators to the Admin Dashboard." Page 3 is the "Admin Approval & Account Management Workflow Page" that "Allows administrators to manage client lifecycle states".
- **Derived-expectation note:** the four failing tests expect the pages to enforce that privilege boundary: an unauthenticated visitor must be sent to `login.html`, and a Client session must not reach `admin.html`. This is derived from the login purpose and role-routing rule (assumption A12, open question Q10 in the shared assumptions file), not from a literal "redirect" sentence in the spec.
- **Why it is one bug:** all four symptoms have the same root cause — the pages never check the session role before rendering, and the login page trusts the role selector. Once logged in as a Client, the dashboard shows an always-visible **Admin Console** link in the top bar; `admin.html` renders for anyone; `login.html` sends any well-formed ID to `admin.html` when the Administrator role is selected.
- **Where in the code (for the team):**
  - `pages/dashboard.html` lines 146–157: `getActiveAccountNumber()` returns the session's client ID only if a session exists; otherwise it falls back to `"ACC-1001"`, so an unauthenticated visit shows a full, working dashboard.
  - `pages/dashboard.html` line 17: the top bar always contains `<a href="admin.html">Admin Console</a>`, with no role check.
  - `pages/admin.html` lines 87–89: the page reads the session only to build the actor name and otherwise renders the account table and action buttons for everyone; there is no redirect when the session is missing or not an Administrator.
  - `pages/login.html` lines 165–169: `if (role === "Administrator")` sets the session and navigates to `admin.html` without checking that the client ID belongs to an administrator (`ACC-9001`).
- **Failing tests and evidence:**
  - **UI-S-01 — `admin.html` opens without logging in.**
    - Steps: clear `localStorage` and `sessionStorage`; open `admin.html` directly.
    - Expected: redirect to `login.html`; no administration data shown.
    - Actual: the Administrator Console renders all 4 accounts; the Suspend action for `ACC-1001` is enabled and every lifecycle action is usable.
    - Test: `AccessControlUiTest.uiS01_adminPageLoadsWithoutLogin` — fails with "admin.html must require an authenticated Administrator and redirect to login.html. Actual: account rows displayed=4, Suspend button enabled=true".
    - Screenshot: <img src="screenshots/bugs/UI-B01_admin_without_login.png" width="720" alt="Admin console open without login: 4 accounts listed and action buttons enabled">
  - **UI-S-02 — `dashboard.html` opens without logging in.**
    - Steps: clear storage; open `dashboard.html` directly.
    - Expected: redirect to `login.html`.
    - Actual: the Client Dashboard opens as Hamzah Elleithy, `ACC-1001`, Verified, `$2,500.00`, with Deposit enabled.
    - Test: `AccessControlUiTest.uiS02_dashboardLoadsWithoutLogin`.
    - Screenshot: <img src="screenshots/bugs/UI-B01_dashboard_without_login.png" width="720" alt="Client dashboard open without login showing ACC-1001 Verified with Deposit enabled">
  - **UI-S-03 — a logged-in Client can open the Admin Console from the dashboard.**
    - Steps: log in as `ACC-1002` / Client; click **Admin Console** in the top bar.
    - Expected: the Client is not allowed to open the Administrator Console (stays on the dashboard or is redirected).
    - Actual: `admin.html` opens with the 4-account table and enabled lifecycle actions.
    - Test: `AccessControlUiTest.uiS03_clientCanOpenAdminConsoleFromDashboard`.
    - Screenshot: <img src="screenshots/bugs/UI-B01_client_opens_admin_console.png" width="720" alt="Admin console opened from a client session via the Admin Console link">
  - **UI-S-04 — a client account gains Administrator privileges by choosing the Administrator role.**
    - Steps: on `login.html` enter `ACC-1001`, password `1234`, role **Administrator**, click Login.
    - Expected: the client ID `ACC-1001` is not an administrator; login is refused or stays on `login.html`.
    - Actual: `admin.html` opens and the top bar reads `Admin (ACC-1001)`; the client can now suspend, close, verify or appeal any account, including its own.
    - Test: `AccessControlUiTest.uiS04_clientAccountGainsAdminPrivilegesBySelectingRole`.
    - Screenshot: <img src="screenshots/bugs/UI-B01_client_id_as_admin.png" width="720" alt="Admin console with top bar showing Admin (ACC-1001) after selecting the Administrator role">
- **Scope note:** these pages are the team's own M3-built UI; this is a defect in our app, not an externally provided constraint. Because the demo has no backend and accepts any 4–8 character alphanumeric password by design, the role selector and the session check are the only privilege boundary — which is exactly what these tests exercise.
- **Suggested fix (not applied — needs M3/team decision):** in `dashboard.html`, require a Client session and use `session.clientId`, removing the `"ACC-1001"` fallback; in `admin.html`, require a session with role `Administrator`, otherwise redirect to `login.html`; show the Admin Console link only for Administrator sessions; in `login.html`, allow the Administrator role only for the administrator account (e.g. `ACC-9001`) and reject other IDs with a visible error.

---

### UI-B02 — `?account=` query parameter lets a signed-in client view and operate another client's account

- **Severity:** High
- **Area:** Client Dashboard — `pages/dashboard.html`
- **Spec rule:** Edited spec, Section 2, Page 1 — Purpose: login lets users "enter the system with appropriate role privileges". Page 2 describes the Client Dashboard as the view "for a client to check their balance, view account status, and perform financial transactions" — i.e. the signed-in client's own account.
- **Derived-expectation note:** same derivation as `UI-B01` (assumption A12, Q10).
- **Root cause:** `getActiveAccountNumber()` in `pages/dashboard.html` lines 146–151 reads `?account=` from the URL and returns it before looking at the session; the comment on line 145 says it was added "for easy testing by M4". The page then loads that account's balance and enables its transaction buttons.
- **Steps to reproduce:**
  1. Open `login.html`, log in as `ACC-1002` / `1234` / **Client** — the dashboard shows Sara Mansour, `ACC-1002`, Suspended, `$850.00`, Deposit enabled, Withdraw and Transfer disabled.
  2. Change the address to `dashboard.html?account=ACC-1001` (or open it in the same tab).
- **Expected:** the signed-in client continues to see only their own account `ACC-1002`.
- **Actual:** the dashboard shows `ACC-1001`, Hamzah Elleithy, `$2,500.00`, Verified, with Deposit, Withdraw and Transfer enabled; transactions made here operate on `ACC-1001`.
- **Failing test:** `AccessControlUiTest.uiS05_queryParameterOverridesLoggedInClientAccount` — "A signed-in client must only see their own account (ACC-1002). Actual: showing account ACC-1001 (Hamzah Elleithy), deposit button enabled=true".
- **Screenshots:**
  - Before (own account): <img src="screenshots/bugs/UI-B02_before_own_account.png" width="720" alt="Dashboard after logging in as ACC-1002 showing Sara Mansour, ACC-1002, Suspended">
  - After changing only the query string: <img src="screenshots/bugs/UI-B02_after_query_override.png" width="720" alt="Same session with ?account=ACC-1001 now showing Hamzah Elleithy, ACC-1001, Verified, all buttons enabled">

---

### UI-B03 — Sub-cent amount `0.001` is accepted as a `$0.00` deposit

- **Severity:** Medium
- **Area:** Client Dashboard — amount validation (`pages/dashboard.html`, `pages/app-state.js` `validateAmountInput`)
- **Spec rule:** Edited spec, Section 2, Page 2 — "Entering negative numbers, zero, or non-numeric characters must display inline input validation errors and prevent submission."
- **Steps to reproduce:**
  1. Open `dashboard.html` for `ACC-1001` (Verified, `$2,500.00`).
  2. Type `0.001` into **Amount ($)** and click **Deposit**.
- **Expected:** `0.001` dollars rounds to `$0.00` (amounts are displayed to two decimals), so the deposit is a zero amount and must be rejected with the inline error `Amount must be greater than $0.00.`; balance stays `$2,500.00` and no transaction is recorded.
- **Actual:** the deposit is accepted with no inline error; the success notification reads `Deposit successful: $0.00 added to ACC-1001.`, the balance remains `$2,500.00`, and a `$0.00` **Deposit** row is added to Recent Activity.
- **Root cause:** `validateAmountInput()` in `pages/app-state.js` checks `numeric <= 0` on line 209 before rounding to cents on line 212 (`Math.round(numeric * 100) / 100`); `0.001` passes the check and then becomes `0` in the stored transaction.
- **Failing test:** `DashboardUiTest.uiD12_subCentAmountIsRejectedAsZero` — "0.001 rounds to $0.00, so it must be rejected as a zero amount ==> expected: <Amount must be greater than $0.00.> but was: <>".
- **Screenshot:** <img src="screenshots/bugs/UI-B03_subcent_deposit_accepted.png" width="720" alt="Deposit of 0.001 accepted: success banner says $0.00 added to ACC-1001 and a $0.00 Deposit appears in Recent Activity">
- **Suggested fix:** round to two decimals first, then reject `value <= 0` (or reject any input with more than two decimal places) in `validateAmountInput()`.

---

### UI-B04 — Hex and scientific-notation literals are accepted as dollar amounts

- **Severity:** Low
- **Area:** Client Dashboard — amount validation (`pages/dashboard.html`, `pages/app-state.js` `validateAmountInput`)
- **Spec rule:** Edited spec, Section 2, Page 2 — "Entering negative numbers, zero, or non-numeric characters must display inline input validation errors and prevent submission." Expected message for this category: `Amount must be a valid number.`
- **Why it is a bug:** a money field should accept plain decimal digits and an optional decimal point. `0x64` and `1e2` contain non-numeric characters (`x`, `e`), yet JavaScript's `Number()` converts them to `100`, so the page silently accepts them as `$100.00` instead of showing the validation error.
- **Steps to reproduce:**
  1. Open `dashboard.html` for `ACC-1001` (`$2,500.00`).
  2. Type `0x64` into **Amount ($)** and click **Deposit** → `$100.00` is deposited, balance `$2,600.00`.
  3. In a fresh state, type `1e2` and click **Deposit** → another `$100.00` is deposited, balance `$2,600.00`.
- **Expected:** inline error `Amount must be a valid number.`, field marked invalid, balance unchanged.
- **Actual:** no inline error; success notification `Deposit successful: $100.00 added to ACC-1001.`; balance becomes `$2,600.00`; a `$100.00` Deposit row is recorded.
- **Root cause:** `validateAmountInput()` in `pages/app-state.js` line 205 uses `Number(trimmed)`, which understands hexadecimal (`0x…`), binary (`0b…`), octal (`0o…`) and scientific (`1e2`) literals. `Number.isFinite()` on line 206 only rejects `NaN` and `±Infinity`.
- **Failing tests:**
  - `DashboardUiTest.uiD13_hexLiteralAmountIsRejected` — "'0x64' must not be accepted as an amount ==> expected: <Amount must be a valid number.> but was: <>".
  - `DashboardUiTest.uiD14_scientificNotationAmountIsRejected` — "'1e2' must not be accepted as an amount ==> expected: <Amount must be a valid number.> but was: <>".
- **Screenshots:**
  - Hex: <img src="screenshots/bugs/UI-B04_hex_amount_accepted.png" width="720" alt="Amount 0x64 accepted: success banner says $100.00 added to ACC-1001, balance $2,600.00">
  - Scientific: <img src="screenshots/bugs/UI-B04_scientific_amount_accepted.png" width="720" alt="Amount 1e2 accepted: success banner says $100.00 added to ACC-1001, balance $2,600.00">
- **Suggested fix:** check the trimmed text against a plain-decimal pattern (e.g. `/^\d+(\.\d{1,2})?$/`) before converting it with `Number()`.

---

## UX observations from manual and exploratory checks

These are **not** part of the 71 automated tests and are not failures of an explicit specification rule. They come from the manual checklist in Section 5 of the report (visual inspection, exploratory input, CDP mobile emulation and DOM inspection); the team can decide which to fix. Screenshots are in `screenshots/ux/`.

- **UX-05 — Stale error messages stay on screen after the field is corrected** *(Low, login and dashboard)*
  - Login: submit `ACC-12` (invalid format) → red banner and inline `Invalid format. Expected format: ACC-XXXX.` appear. Correct the field to `ACC-1001` → the banner and the inline error stay visible even though the value is now valid (until Login is pressed again).
  - Dashboard: deposit `abc` → inline and banner `Amount must be a valid number.`; change the amount to `100` → the error and red notification remain until Deposit is pressed again.
  - Evidence: <img src="screenshots/ux/UX-05_stale_error_login.png" width="560" alt="Login page: field corrected to ACC-1001 but the invalid-format error is still shown"> <img src="screenshots/ux/UX-05_stale_error_dashboard.png" width="640" alt="Dashboard: amount changed to 100 but the not-a-number error is still shown">
  - Suggestion: clear a field's inline error (and its `invalid` class) on `input`, and dismiss the error banner when the user edits the offending field.

- **UX-06 — Withdrawal-over-balance message does not say what went wrong** *(Low, dashboard)*
  - Withdrawing `9999` from a `$2,500.00` balance shows `Withdrawal failed: Insufficient funds, suspended/closed account, or invalid amount.` — three possible causes in one sentence, so a user with a normal Verified account and enough balance for smaller amounts is not told it was simply "insufficient funds".
  - Evidence: <img src="screenshots/ux/UX-06_ambiguous_withdraw_message.png" width="640" alt="Withdraw 9999 from 2500 shows the combined insufficient funds, suspended/closed, or invalid amount error">
  - Suggestion: use a specific message such as "Withdrawal failed: Insufficient funds." for the balance check while keeping the generic message for bypass attempts on locked accounts.

- **UX-07 — Thousands separators are rejected as "not a valid number"** *(Low, dashboard)*
  - Typing `1,000` as the amount shows `Amount must be a valid number.` and blocks the deposit. Many users write money with commas; the message suggests a typing mistake rather than the accepted format.
  - Evidence: <img src="screenshots/ux/UX-07_comma_amount_rejected.png" width="640" alt="Amount 1,000 rejected with Amount must be a valid number.">
  - Suggestion: strip commas before validation, or state the accepted format next to the field.

- **UX-08 — Dashboard and Admin Console overflow horizontally on mobile widths** *(Medium, dashboard and admin)*
  - Measured with Chrome DevTools mobile emulation at 390 × 844: the login page fits exactly (390 px), the dashboard needs 405 px (15 px overflow) and the admin console needs 497 px (107 px overflow). At 360 × 780 the dashboard and admin pages still need 405 px and 497 px. At 768 × 1024 all three pages fit. The spec does not state a mobile requirement, so this is an observation for the team.
  - Visible effects at 390 px: the top-bar title wraps onto 2–4 lines, the "Admin Console" button wraps onto three lines and the "Logout" button is clipped at the right edge; in the admin console the table is 522 px wide (its Status and Lifecycle Actions columns are off-screen and the page scrolls sideways), with action buttons extending past the viewport.
  - Evidence: <img src="screenshots/ux/UX-08_mobile_390_login.png" width="240" alt="Login page at 390 px: fits cleanly"> <img src="screenshots/ux/UX-08_mobile_390_dashboard.png" width="240" alt="Dashboard at 390 px: top bar wraps, Logout clipped, content overflows"> <img src="screenshots/ux/UX-08_mobile_390_admin.png" width="240" alt="Admin console at 390 px: top bar and table overflow horizontally">
  - Suggestion: allow the top bar to wrap or collapse to a menu below 640 px, let the table scroll inside its `.table-wrap` container without widening the page, and add a `min-width: 0` / smaller font for the table on narrow screens.

- **UX-09 — "Reset Demo Data" wipes all state without confirmation** *(Low, admin console)*
  - Clicking **Reset Demo Data** immediately restores every account to its seeded state (a Suspended account becomes Verified again) and replaces the whole audit log with the single Initialize entry. No confirmation dialog is shown; the notification `Demo accounts and audit log have been reset to their initial states.` appears only after the reset.
  - Evidence: <img src="screenshots/ux/UX-09_reset_demo_without_confirmation.png" width="720" alt="Admin console after clicking Reset Demo Data: accounts restored to Verified and audit log reset">
  - Suggestion: ask for confirmation before resetting, or restrict the button to demo/testing mode.

### Additional notes (not UI bugs)

- **A11Y-01 — Invalid fields are not announced to assistive technology** *(accessibility, login; spot check)*
  - The error banner has `role="alert"` and `aria-live="polite"`, so its text should be announced.
  - Invalid inputs only receive the CSS class `invalid`; `aria-invalid` and `aria-describedby` are absent (`null`) on the client ID, password and role fields, so a screen-reader user is not told which field is wrong or which inline message belongs to it. No screen-reader or automated accessibility audit was run (report limitation 17).
- **Code-review note — Daily transfer limit resets at 02:00/03:00 Cairo time, not local midnight** *(dashboard state logic, not reproduced in the UI)*
  - `getTodayKey()` in `pages/app-state.js` (line 97–99) returns `new Date().toISOString().slice(0, 10)`, which is the **UTC date**. `refreshDailyTransferCounter()` resets `dailyTransferred` when that key changes, i.e. at 00:00 UTC — 02:00 in Cairo during winter (03:00 with daylight saving). A client transferring at 01:00 and again at 03:00 local time can be treated as if the day changed between the two transfers. The automated suite verifies the limit and its persistence within the same day (`UI-D-28` to `UI-D-31`) but cannot cross midnight without a controllable clock. Suggested fix: build the key from local date parts (`getFullYear()`, `getMonth()`, `getDate()`).
- **Cosmetic difference, not logged** — the transfer failure message in `app-state.js` ends with a trailing period after `($1,000.00)` while the specification quote has none. The tests strip one trailing period before comparing (`normalizeMessage()`), so this is not a bug.

---

## How these findings were produced

| Finding | Method | Test / evidence |
|---|---|---|
| `UI-B01`, `UI-B02` | Automated Selenium tests in `src/test/java/ui/AccessControlUiTest.java` + screenshots | `screenshots/bugs/UI-B01_*`, `UI-B02_*` |
| `UI-B03`, `UI-B04` | Automated Selenium tests in `src/test/java/ui/DashboardUiTest.java` + screenshots | `screenshots/bugs/UI-B03_*`, `UI-B04_*` |
| `UX-05` to `UX-09`, `A11Y-01` | Manual checklist / exploratory JUnit runner reusing `UiTestBase` (removed after evidence capture) | `screenshots/ux/*` |
| Daily-limit day key | Static code review of `pages/app-state.js` | none (reasoning above) |
