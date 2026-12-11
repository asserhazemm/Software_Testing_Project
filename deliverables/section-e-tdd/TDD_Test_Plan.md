# Section E: TDD Test Plan — Client Credit Score Check

**Owner:** M5
**Class under development:** `banking.CreditScoreChecker`
**Test class:** `src/test/java/banking/CreditScoreCheckerTest.java`

---

## 1. Requirement (from the guidelines, section 7)

Inputs: `creditScore` (int), `amount` (double), `accountStatus` (String).

| Rule | Condition | Expected behaviour |
|---|---|---|
| R1 | Status is `Closed` or `Suspended` | Return `false`, whatever the score |
| R2 | Score is below 300 or above 850 | Throw `IllegalArgumentException("Invalid credit score. Score must be between 300 and 850.")` |
| R3 | Amount is $500.00 or less | Permitted (`true`) if the account is `Verified` |
| R4 | Amount is above $500.00 and score is 600 or more | Return `true` |
| R5 | Amount is above $500.00 and score is below 600 | Return `false` with message `Transaction denied: Credit score below 600 threshold for high-value requests.` |

## 2. Design decided before writing tests

```java
public class CreditScoreChecker {
    public boolean checkCredit(int creditScore, double amount, String accountStatus);
    public String getLastMessage();   // explains the last decision
}
```

The method returns `boolean`, so the denial message of R5 cannot be returned directly.
We store it in the object and expose it through `getLastMessage()`.

## 3. Assumptions (the spec does not say; logged in the shared assumptions file)

| ID | Assumption | Why |
|---|---|---|
| A1 | Status is checked **before** the score range. A Closed account with score 900 returns `false`, it does not throw. | R1 says "regardless of score". |
| A2 | Only `Verified` accounts can be approved. `Unverified` (or any other / null status) returns `false`. | R3 says "permitted if Verified"; the state descriptions say Unverified has no transactions. |
| A3 | An amount of zero, negative, or NaN returns `false`. | The rest of the system rejects `amount <= 0`; finding #11 showed NaN corrupts balances. |
| A4 | Status names are case-sensitive (`"Verified"`, not `"verified"`). | Matches `Account` in the code package. |
| A5 | Boundaries: 300 and 850 are valid; exactly $500.00 counts as "500 or less"; exactly 600 counts as "600 or more". | Spec wording: "between 300 and 850", "<= 500.00", ">= 600". |

## 4. Test cases

Technique used: equivalence partitioning + boundary value analysis on score (300/850, 600) and amount (500.00 / 500.01).

| ID | Rule | Status | Score | Amount | Expected result | Expected message |
|---|---|---|---|---|---|---|
| TDD-01 | R1 | Closed | 700 | 100.00 | `false` | denial (account status) |
| TDD-02 | R1 | Suspended | 700 | 100.00 | `false` | denial (account status) |
| TDD-03 | R1, A1 | Closed | 900 | 100.00 | `false` (no exception) | denial (account status) |
| TDD-04 | R1, A1 | Suspended | 200 | 100.00 | `false` (no exception) | denial (account status) |
| TDD-05 | R2 | Verified | 299 | 100.00 | `IllegalArgumentException` | `Invalid credit score. Score must be between 300 and 850.` |
| TDD-06 | R2 | Verified | 851 | 100.00 | `IllegalArgumentException` | same as above |
| TDD-07 | R3, A5 | Verified | 300 | 100.00 | `true` | — |
| TDD-08 | R3, A5 | Verified | 850 | 100.00 | `true` | — |
| TDD-09 | R3, A5 | Verified | 599 | 500.00 | `true` | — |
| TDD-10 | R5 | Verified | 599 | 500.01 | `false` | `Transaction denied: Credit score below 600 threshold for high-value requests.` |
| TDD-11 | R4, A5 | Verified | 600 | 500.01 | `true` | — |
| TDD-12 | R5 | Verified | 300 | 500.01 | `false` | low-score denial (as TDD-10) |
| TDD-13 | R4 | Verified | 850 | 1000.00 | `true` | — |
| TDD-14 | A2 | Unverified | 700 | 100.00 | `false` | denial (account status) |
| TDD-15 | A2 | null | 700 | 100.00 | `false` | denial (account status) |
| TDD-16 | A3 | Verified | 700 | 0.00 | `false` | invalid amount |
| TDD-17 | A3 | Verified | 700 | -50.00 | `false` | invalid amount |
| TDD-18 | A3 | Verified | 700 | NaN | `false` | invalid amount |
| TDD-19 | R4 | Verified | 700 | 100.00 | `true` | message is reset to `Transaction approved.` after an earlier denial |

Total: 19 tests. Every rule R1–R5 and every assumption A1–A5 is covered by at least one test.
