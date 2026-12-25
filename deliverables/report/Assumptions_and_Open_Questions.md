# Shared Assumptions and Open Questions

**Kept by:** M5. Everyone: add a row when you assume something the spec does not say.

## Open questions for the doctor / TA

| # | Question | Raised by | Our working assumption |
|---|---|---|---|
| Q1 | Sections 1, 5 and 6 of the guidelines PDF are missing from our copy. Can we get them? | M5 | — |
| Q2 | Which `Account` version do we mutate: the PDF snippet or the code package? | M1 | Test and mutate the provided `Account` in `BankingSystemCodePackage.java` (3-argument constructor), not the older 2-argument PDF snippet |
| Q3 | Credit check: does a Closed account with score 900 return `false` or throw? | M5 | Status is checked first → `false` |
| Q4 | How is the denial message returned when the method returns `boolean`? | M5 | `getLastMessage()` on `CreditScoreChecker` |
| Q5 | Do credit checks apply to Unverified accounts? | M5 | Only Verified is approved |
| Q6 | Section 4 says score ≥ 600 is allowed "up to the standard limit"; section 7 says approved above $500. Which applies? | M5 | Section 7 (no upper cap in the credit check; the $1,000 transfer limit is a separate rule) |
| Q7 | Is the Client ID prefix `ACC-` case-sensitive? | M3/M4 | Yes |
| Q8 | If a field has several errors at once, which message shows first? | M3/M4 | Order listed in the spec table |
| Q9 | **The state diagram picture contradicts the transition list and state matrix.** The picture shows Unverified --Violation--> Suspended and an Appeal arrow from Closed to Suspended. The text says Appeal goes Suspended → Verified, and the matrix says Closed is terminal and Violation only applies to Verified. Which is correct? | M5 | **Team decision: use the state diagram picture plus the transitions list written above it** (see A6). Where the code disagrees with this model, the failing tests are reported as spec-vs-code findings |
| Q10 | Does “authenticate and enter the system with appropriate role privileges” (Page 1 purpose) require the pages to block direct URL access without login and stop a Client from opening the admin page or another client's account? | M4 | Yes — `dashboard.html` and `admin.html` require a matching session role, and the dashboard shows only the signed-in client's account. The current pages do not, so UI-S-01 to UI-S-05 fail and are logged as UI-B01 / UI-B02 |
| Q11 | Should a sub-cent amount such as `0.001` be rejected as `$0.00`, and are JavaScript numeric literals (`0x64`, `1e2`) accepted as amount input? | M4 | Amounts are plain decimal currency values with at most 2 decimals: `0.001` rounds to `$0.00` and is rejected as zero (UI-B03); `0x64` and `1e2` contain non-numeric characters and are rejected as not a number (UI-B04) |
| Q12 | When a password violates two rules at once (e.g. 9 characters including a space), which error is shown? | M4 | Rules are checked in spec-table order: too short → too long → alphanumeric-only |

## Assumptions

| ID | Area | Assumption | Owner |
|---|---|---|---|
| A1 | TDD | Status is checked before the score range | M5 |
| A2 | TDD | Only `Verified` can be approved; Unverified and null are denied | M5 |
| A3 | TDD | Zero, negative and NaN amounts are denied by the credit check | M5 |
| A4 | TDD | Status names are case-sensitive | M5 |
| A5 | TDD | 300, 850, $500.00 and 600 are on the "allowed" side of each boundary | M5 |
| A6 | State-based | The reference model for state tests is the state diagram picture **combined with** the transitions list written above it (the state matrix is not used). Valid transitions: Unverified → Verified (Verify); Verified → Suspended (Violation); Unverified → Suspended (Violation, from the diagram); Suspended → Verified (Appeal); Closed → Suspended (Appeal, from the diagram); any state → Closed (AdminAction). The code agrees with all of these except the two taken only from the diagram: it rejects Unverified → Suspended (`Violation` only acts on Verified) and Closed → Suspended (Closed never changes). Those two tests are expected to fail and are reported as findings | M3 |
| A7 | UI | The pages are a standalone client-side demo (`localStorage`, no backend). A Client login only checks that the ID exists in the seeded accounts; any password that passes format validation is accepted (the demo box says “any valid 4–8 alphanumeric password”). Password correctness is therefore not tested | M4 |
| A8 | UI | Surrounding whitespace in the Client ID, amount and target account is trimmed before validation and accepted (`UI-L-05`) | M4 |
| A9 | UI | Status label colour oracle = computed CSS colours: Verified green `rgb(21, 128, 61)`, Suspended orange `rgb(194, 65, 12)`, Closed red `rgb(185, 28, 28)`; the spec names no colour for Unverified, so the app's grey `rgb(71, 85, 105)` is asserted as the team colour | M4 |
| A10 | UI | Suspended accounts may still deposit; only Withdraw and Transfer are disabled (edited spec, Page 2) | M4 |
| A11 | UI | Unverified accounts cannot deposit, withdraw, transfer or receive transfers; all transaction buttons are disabled (derived from “Unverified: No deposits or withdrawals permitted” and the state descriptions) | M4 |
| A12 | UI | Clients may only see their own account and the Admin Console requires an Administrator session (derived from the login purpose clause). The current pages have no such guard — logged as UI-B01 / UI-B02 | M4 |
| A13 | UI | `app-state.js` ends the transfer failure message with a full stop after `($1,000.00)`; the tests strip one trailing period before comparing with the spec quote (cosmetic, not logged) | M4 |
