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

## Assumptions

| ID | Area | Assumption | Owner |
|---|---|---|---|
| A1 | TDD | Status is checked before the score range | M5 |
| A2 | TDD | Only `Verified` can be approved; Unverified and null are denied | M5 |
| A3 | TDD | Zero, negative and NaN amounts are denied by the credit check | M5 |
| A4 | TDD | Status names are case-sensitive | M5 |
| A5 | TDD | 300, 850, $500.00 and 600 are on the "allowed" side of each boundary | M5 |
| A6 | State-based | The reference model for state tests is the state diagram picture **combined with** the transitions list written above it (the state matrix is not used). Valid transitions: Unverified → Verified (Verify); Verified → Suspended (Violation); Unverified → Suspended (Violation, from the diagram); Suspended → Verified (Appeal); Closed → Suspended (Appeal, from the diagram); any state → Closed (AdminAction). The code agrees with all of these except the two taken only from the diagram: it rejects Unverified → Suspended (`Violation` only acts on Verified) and Closed → Suspended (Closed never changes). Those two tests are expected to fail and are reported as findings | M3 |
