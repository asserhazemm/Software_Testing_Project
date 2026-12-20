# Section D: State-Based Testing & GUI Handoff (Member 3)

**Owner:** Member 3 (Developer & State-Based Testing Lead)
**Weight:** 20% of final grade (Section D)
**Automated Test Suite:** [`src/test/java/banking/StateBasedTest.java`](../../src/test/java/banking/StateBasedTest.java)
**Built Web Pages:** `pages/login.html`, `pages/dashboard.html`, `pages/admin.html`

---

## 1. Authoritative Account Lifecycle Diagram

```mermaid
stateDiagram-v2
    [*] --> Unverified : Register (constructor)
    Unverified --> Verified : AdminVerify ("Verify") [KYC verified]
    Unverified --> Closed : AdminReject ("AdminAction") [Invalid docs / timeout]
    Verified --> Suspended : Violation ("Violation") [Suspicious activity]
    Verified --> Closed : AdminClose ("AdminAction")
    Suspended --> Verified : Appeal ("Appeal") [Client appeal + fee paid]
    Suspended --> Closed : AdminClose ("AdminAction")
    Closed --> [*]
```

---

## 2. Spec Events vs. Java Trigger Mapping

| Spec Event | Java `updateStatus` Trigger | Guard Condition (from Spec) |
|---|---|---|
| `Register` | *(none — constructor only)* | Initial account creation |
| `AdminVerify` | `"Verify"` | KYC verified |
| `AdminReject` | `"AdminAction"` | Invalid documents or timeout *(unverified only in spec)* |
| `Violation` | `"Violation"` | Suspicious activity detected |
| `AdminClose` | `"AdminAction"` | Admin closure *(verified/suspended only in spec)* |
| `Appeal` | `"Appeal"` | Client appeal approved & fee paid |

---

## 3. Authoritative 20-Cell Transition Matrix

4 states × 5 events = **20 cells** (**6 valid**, **14 illegal**).

| Current State | AdminVerify (`"Verify"`) | AdminReject (`"AdminAction"`) | Violation (`"Violation"`) | AdminClose (`"AdminAction"`) | Appeal (`"Appeal"`) |
|---|---|---|---|---|---|
| **Unverified** | → `Verified` | → `Closed` | Illegal | Illegal | Illegal |
| **Verified** | Illegal | Illegal | → `Suspended` | → `Closed` | Illegal |
| **Suspended** | Illegal | Illegal | Illegal | → `Closed` | → `Verified` |
| **Closed** | Illegal | Illegal | Illegal | Illegal | Illegal |

---

## 4. State-Based Test Case Table (`ST-01` to `ST-36`)

### 4.1 20-Cell Transition Matrix Tests (`ST-01` – `ST-20`)

| ID | Precondition | Input | Expected (Spec) | Actual (Code) | Pass/Fail |
|---|---|---|---|---|---|
| `ST-01` | Status = `Unverified` | `updateStatus("Verify")` (AdminVerify) | Status → `Verified` | Status = `Verified` | Pass |
| `ST-02` | Status = `Unverified` | `updateStatus("AdminAction")` (AdminReject) | Status → `Closed` | Status = `Closed` | Pass |
| `ST-03` | Status = `Unverified` | `updateStatus("Violation")` | No change (`Unverified`) | Status = `Unverified` | Pass |
| `ST-04` | Status = `Unverified` | `updateStatus("AdminAction")` (AdminClose) | Illegal (`Unverified`) | Status = `Closed` *(unguarded)* | **Spec Mismatch** |
| `ST-05` | Status = `Unverified` | `updateStatus("Appeal")` | No change (`Unverified`) | Status = `Unverified` | Pass |
| `ST-06` | Status = `Verified` | `updateStatus("Verify")` | No change (`Verified`) | Status = `Verified` | Pass |
| `ST-07` | Status = `Verified` | `updateStatus("AdminAction")` (AdminReject) | Illegal (`Verified`) | Status = `Closed` *(unguarded)* | **Spec Mismatch** |
| `ST-08` | Status = `Verified` | `updateStatus("Violation")` | Status → `Suspended` | Status = `Suspended` | Pass |
| `ST-09` | Status = `Verified` | `updateStatus("AdminAction")` (AdminClose) | Status → `Closed` | Status = `Closed` | Pass |
| `ST-10` | Status = `Verified` | `updateStatus("Appeal")` | No change (`Verified`) | Status = `Verified` | Pass |
| `ST-11` | Status = `Suspended` | `updateStatus("Verify")` | No change (`Suspended`) | Status = `Suspended` | Pass |
| `ST-12` | Status = `Suspended` | `updateStatus("AdminAction")` (AdminReject) | Illegal (`Suspended`) | Status = `Closed` *(unguarded)* | **Spec Mismatch** |
| `ST-13` | Status = `Suspended` | `updateStatus("Violation")` | No change (`Suspended`) | Status = `Suspended` | Pass |
| `ST-14` | Status = `Suspended` | `updateStatus("AdminAction")` (AdminClose) | Status → `Closed` | Status = `Closed` | Pass |
| `ST-15` | Status = `Suspended` | `updateStatus("Appeal")` | Status → `Verified` | Status = `Verified` | Pass |
| `ST-16` | Status = `Closed` | `updateStatus("Verify")` | No change (`Closed`) | Status = `Closed` | Pass |
| `ST-17` | Status = `Closed` | `updateStatus("AdminAction")` (AdminReject) | Illegal (`Closed`) | Status = `Closed` *(no guard)* | Pass (state unchanged) |
| `ST-18` | Status = `Closed` | `updateStatus("Violation")` | No change (`Closed`) | Status = `Closed` | Pass |
| `ST-19` | Status = `Closed` | `updateStatus("AdminAction")` (AdminClose) | Illegal (`Closed`) | Status = `Closed` *(no guard)* | Pass (state unchanged) |
| `ST-20` | Status = `Closed` | `updateStatus("Appeal")` | No change (`Closed`) | Status = `Closed` | Pass |

### 4.2 Unknown Trigger Test (`ST-21`)

| ID | Precondition | Input | Expected | Actual | Pass/Fail |
|---|---|---|---|---|---|
| `ST-21` | `Verified`, `Suspended`, `Unverified` | `"UnknownTrigger"`, `"Reset"`, `""` | Status unchanged | Status unchanged | Pass |

### 4.3 State-Dependent Feature Access Tests (`ST-22` – `ST-33`)

| ID | Precondition | Input | Expected (Spec) | Actual (Code) | Pass/Fail |
|---|---|---|---|---|---|
| `ST-22` | Status = `Unverified`, bal = `100` | `deposit(50)` | `false` (forbidden) | `true` (bal = `150`) | **Fail (Bug #1)** |
| `ST-23` | Status = `Unverified`, bal = `100` | `withdraw(50)` | `false` (forbidden) | `true` (bal = `50`) | **Fail (Bug #2)** |
| `ST-24` | Status = `Unverified`, bal = `200` | `transfer(verified, 50, 1000)` | `false` (forbidden) | `true` (bal = `150`) | **Fail (Bug #3)** |
| `ST-25` | Status = `Verified`, bal = `1000` | `deposit(250)` | `true`, bal = `1250` | `true`, bal = `1250` | Pass |
| `ST-26` | Status = `Verified`, bal = `1000` | `withdraw(200)` | `true`, bal = `800` | `true`, bal = `800` | Pass |
| `ST-27` | Status = `Verified`, bal = `1000` | `transfer(verified, 300, 1000)` | `true`, bal = `700`/`800` | `true`, bal = `700`/`800` | Pass |
| `ST-28` | Status = `Suspended`, bal = `500` | `deposit(100)` | `true`, bal = `600` | `true`, bal = `600` | Pass |
| `ST-29` | Status = `Suspended`, bal = `500` | `withdraw(100)` | `false`, bal = `500` | `false`, bal = `500` | Pass |
| `ST-30` | Status = `Suspended`, bal = `500` | `transfer(verified, 100, 1000)` | `false`, bal = `500` | `false`, bal = `500` | Pass |
| `ST-31` | Status = `Closed`, bal = `100` | `deposit(50)` | `false`, bal = `100` | `false`, bal = `100` | Pass |
| `ST-32` | Status = `Closed`, bal = `100` | `withdraw(50)` | `false`, bal = `100` | `false`, bal = `100` | Pass |
| `ST-33` | Status = `Closed`, bal = `500` | `transfer` (as source & target) | `false`, no balance change | `false`, no balance change | Pass |

### 4.4 End-to-End Lifecycle Scenarios (`ST-34` – `ST-36`)

| ID | Precondition | Input | Expected | Actual | Pass/Fail |
|---|---|---|---|---|---|
| `ST-34` | New `Unverified` account, bal = `0` | `Verify` → deposit `1000` → `Violation` → withdraw blocked → `Appeal` → withdraw `100` → `AdminAction` → deposit/withdraw blocked → `Appeal` blocked | Final status `Closed`, bal `900` | Final status `Closed`, bal `900` (all assertions passed) | Pass |
| `ST-35` | New `Unverified` account, bal = `0` | `AdminAction` (reject) → `Verify` blocked → deposit blocked | Status `Closed`, deposit `false` | Status `Closed`, deposit `false` | Pass |
| `ST-36` | `Verified` account in `ClientController`, bal = `1000` | Withdraw `200` → `Violation` → withdraw `200` | First succeeds; second returns failure msg; bal `800` | First succeeded; second returned exact failure msg; bal `800` | Pass |

> **Maven Execution Result:** Executed via `mvn test -Dtest=StateBasedTest` (IntelliJ bundled Maven + JDK 23 compiling at release 17): **`Tests run: 38, Failures: 0, Errors: 0, Skipped: 0`** (`ST-21` is parameterized with 3 inputs). JaCoCo report generated at `target/site/jacoco/index.html`.

---

## 5. Spec-vs-Code Findings for the Shared Bug Log

| # | Issue | Spec Rule | Code Behavior (`BankingSystemCodePackage.java`) |
|---|---|---|---|
| 1 | Unverified deposit allowed | Unverified accounts cannot deposit | `deposit()` only checks `Closed` |
| 2 | Unverified withdrawal allowed | Unverified accounts cannot withdraw | `withdraw()` only checks `Closed`/`Suspended` |
| 3 | Unverified transfer allowed | Unverified accounts cannot transfer | `transfer()` only checks `Closed`/`Suspended` |
| 4 | Shared `"AdminAction"` trigger without guard | `AdminReject` only from `Unverified`; `AdminClose` only from `Verified`/`Suspended` | `updateStatus("AdminAction")` sets `Closed` unconditionally from any state |
| 5 | Missing `Register` method | `Register → Unverified` initial transition | Only the constructor sets initial status |
| 6 | Trigger naming difference | `AdminVerify`, `AdminReject`, `AdminClose` | `"Verify"`, `"AdminAction"` |

---

## 6. GUI Handoff Notes for Member 4 (Section C UI Testing)

The three built pages are located in `pages/` and share client-side state via `pages/app-state.js` (`localStorage`):

| File | Purpose |
|---|---|
| `pages/login.html` | Validates Client ID (`ACC-XXXX`), password (4–8 alphanumeric), and role with exact spec error messages; routes to `dashboard.html` or `admin.html`. |
| `pages/dashboard.html` | Shows summary card with colored status badge (Green = `Verified`, Orange = `Suspended`, Red = `Closed`, Gray = `Unverified`), amount/target inputs, state-dependent buttons, inline validation, and recent activity. |
| `pages/admin.html` | Displays all client accounts with per-row lifecycle buttons (only legal transitions enabled) and a live Activity/Audit Log. |
| `pages/styles.css` | Shared responsive styling. |
| `pages/app-state.js` | Shared `localStorage` state store, daily `$1,000.00` transfer limit tracking, authoritative 20-cell transition enforcement, and backend-style rejection even if disabled buttons are bypassed. |

### Demo Accounts Seeded Automatically
- `ACC-1001` — Hamzah Elleithy (**Verified**, `$2,500.00`)
- `ACC-1002` — Sara Mansour (**Suspended**, `$850.00`)
- `ACC-1003` — Omar Hassan (**Closed**, `$0.00`)
- `ACC-1004` — Lina Farouk (**Unverified**, `$0.00`)
- `ACC-9001` — Use role **Administrator** to open `admin.html`

### Quick Ways for M4 to Test Edge Cases
- **Cross-tab Suspend test:** Open `dashboard.html?account=ACC-1001` in Tab 1 and `admin.html` in Tab 2. Click **Suspend** in Tab 2 — Tab 1 immediately turns Orange (`Suspended`) and disables Withdraw/Transfer.
- **Bypass disabled button test:** Remove the `disabled` attribute in DevTools or call `window.BankApp.processWithdrawal("ACC-1002", 50)` in the Console — it is still rejected with an error.
- **Reset state:** Click **Reset Demo Data** in the top bar of `admin.html`.
