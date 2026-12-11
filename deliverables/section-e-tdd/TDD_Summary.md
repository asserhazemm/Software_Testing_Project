# Section E: TDD Summary — Client Credit Score Check

**Owner:** M5
**Feature:** Client Credit Score Check (guidelines section 7)
**Code:** `src/main/java/banking/CreditScoreChecker.java`
**Tests:** `src/test/java/banking/CreditScoreCheckerTest.java` (19 tests)
**Test plan:** [TDD_Test_Plan.md](TDD_Test_Plan.md)
**Evidence:** [evidence/](evidence/)

---

## 1. What is TDD?

Test-Driven Development means writing the tests **before** the code. Work goes in short cycles:

| Phase | What happens | What it proves |
|---|---|---|
| **Red** | Write tests for behaviour that does not exist yet. Run them: they fail. | The tests can detect missing behaviour (they are not tests that always pass). |
| **Green** | Write the simplest code that makes every test pass. | The code meets the requirement, no more. |
| **Refactor** | Clean the code without changing what it does. Run the tests again: still green. | The cleanup broke nothing. |

## 2. Requirement

| Rule | Condition | Result |
|---|---|---|
| R1 | Status Closed or Suspended | `false`, whatever the score |
| R2 | Score outside 300–850 | `IllegalArgumentException("Invalid credit score. Score must be between 300 and 850.")` |
| R3 | Amount ≤ $500.00 | permitted if Verified |
| R4 | Amount > $500.00 and score ≥ 600 | `true` |
| R5 | Amount > $500.00 and score < 600 | `false` + `Transaction denied: Credit score below 600 threshold for high-value requests.` |

## 3. Design decisions made before coding

1. **Separate class.** The check lives in a new class, `CreditScoreChecker`, instead of changing `TransactionProcessor.validateTransactionMetrics`. That method is the white-box target of Section B, so changing it would invalidate M2's control-flow graphs.
2. **Returning the message.** The method returns `boolean`, but R5 also asks for a message. We keep the reason for the last decision inside the object and expose it with `getLastMessage()`.
3. **Order of checks.** Status first, then score range, then amount. R1 says "regardless of score", so a Closed account with score 900 must return `false` and must not throw.

## 4. Assumptions

The spec is silent on these points. Each one is covered by a test so the behaviour is fixed and visible.

| ID | Assumption | Test |
|---|---|---|
| A1 | Status is checked before the score range | TDD-03, TDD-04 |
| A2 | Only `Verified` can be approved; `Unverified` and `null` are denied | TDD-14, TDD-15 |
| A3 | Zero, negative and NaN amounts are denied | TDD-16, 17, 18 |
| A4 | Status names are case-sensitive | (matches `Account` class) |
| A5 | 300, 850, $500.00 and 600 are on the "allowed" side of each boundary | TDD-07, 08, 09, 11 |

## 5. The cycle, step by step

### Step 1: Test plan

We wrote 19 test cases first ([TDD_Test_Plan.md](TDD_Test_Plan.md)) using equivalence partitioning (one test per kind of input) and boundary value analysis (299/300, 850/851, 599/600, 500.00/500.01).

### Step 2: Stub

A stub is a placeholder that compiles but does nothing real. Ours always returns `false` and an empty message.
Snapshot: [evidence/1_stub/CreditScoreChecker_stub.java](evidence/1_stub/CreditScoreChecker_stub.java)

### Step 3: Red — tests written, run against the stub

**Result: 19 run, 17 failed, 2 passed.** Full output: [evidence/2_red_test_run.txt](evidence/2_red_test_run.txt)

![Red: 17 tests failed, 2 passed (IntelliJ)](evidence/screenshots/01_red_17_failed.jpg)

![Red: detail of failing R1 tests; TDD-04 passes by accident](evidence/screenshots/02_red_detail.jpg)

| Group | Run | Failed |
|---|---|---|
| R1 blocked statuses | 4 | 3 |
| R2 score range | 4 | 4 |
| R3–R5 high-value threshold | 5 | 5 |
| Assumptions | 6 | 5 |

**Why did 2 tests pass against an empty stub?** TDD-04 (Suspended, score 200) and TDD-15 (null status) only check that the answer is `false`, and the stub always returns `false`. This shows why a suite needs tests that expect `true` as well. Without TDD-07, 08, 09, 11, 13 and 19, a method that always says "no" would look correct. Most of the other "deny" tests also check the exact message, so the stub fails them.

### Step 4: Green — simplest code that passes

We wrote four `if` statements in the order of the rules, with the numbers and messages written inline.
Snapshot: [evidence/3_green/CreditScoreChecker_green.java](evidence/3_green/CreditScoreChecker_green.java)

**Result: 19 run, 0 failed.** Full output: [evidence/4_green_test_run.txt](evidence/4_green_test_run.txt)

![Green: 19 tests passed, Green code in the editor (IntelliJ)](evidence/screenshots/03_green_19_passed.jpg)

Two details worth noting:
- `"Verified".equals(accountStatus)` puts the constant first, so a `null` status returns `false` instead of crashing with a `NullPointerException` (TDD-15).
- The amount check is written as `!(amount > 0)` rather than `amount <= 0`. Every comparison with `NaN` is false, so `amount <= 0` would let NaN through, while `!(amount > 0)` rejects it (TDD-18). This is the same bug as finding #11, where `Account.deposit(Double.NaN)` corrupts the balance.

### Step 5: Refactor

Behaviour unchanged. Changes:

| Before (Green) | After (Refactor) |
|---|---|
| Magic numbers `300`, `850`, `600`, `500.00` | Named constants `MIN_CREDIT_SCORE`, `MAX_CREDIT_SCORE`, `HIGH_VALUE_MIN_SCORE`, `HIGH_VALUE_THRESHOLD` |
| Messages typed inline | Message constants `MSG_INVALID_SCORE`, `MSG_LOW_SCORE`, ... |
| All logic in one method | One small helper per rule: `isStatusAllowed`, `validateScoreRange`, `isPositive`, `isHighValue`, `deny` |
| Set message + `return false` repeated 3 times | Single `deny(reason)` helper |
| No documentation | Javadoc on the class and public methods |

The main method now reads like the requirement:

```java
if (!isStatusAllowed(accountStatus)) {
    return deny(MSG_STATUS_DENIED);
}
validateScoreRange(creditScore);
if (!isPositive(amount)) {
    return deny(MSG_INVALID_AMOUNT);
}
if (isHighValue(amount) && creditScore < HIGH_VALUE_MIN_SCORE) {
    return deny(MSG_LOW_SCORE);
}
lastMessage = MSG_APPROVED;
return true;
```

**Result: 19 run, 0 failed.** Full output: [evidence/5_refactor_test_run.txt](evidence/5_refactor_test_run.txt)

![Refactor: 19 tests still pass, refactored checkCredit in the editor (IntelliJ)](evidence/screenshots/04_refactor_19_passed.jpg)

### Step 6: Coverage

JaCoCo on the final code: **100% of lines (20/20), 100% of branches (16/16), 100% of methods (8/8).** See [evidence/6_coverage.md](evidence/6_coverage.md).

## 6. Results summary

| Phase | Tests run | Passed | Failed |
|---|---|---|---|
| Red (stub) | 19 | 2 | 17 |
| Green | 19 | 19 | 0 |
| Refactor | 19 | 19 | 0 |

## 7. Lessons learned

1. **Writing tests first forced decisions early.** Questions like "does Closed + score 900 throw or return false?" came up while writing tests, before any code existed. We recorded them as assumptions instead of discovering them later as bugs.
2. **A stub that always says "no" passes "no" tests.** The 2 accidental passes in the Red phase showed that a suite needs tests for both outcomes and should check messages, not just `true`/`false`.
3. **Boundary tests caught the details.** 500.00 vs 500.01 and 599 vs 600 pin down `>` vs `>=`. A mutant that swaps them would be killed by TDD-09 or TDD-11.
4. **The tests made refactoring safe.** We changed every line of the method and had proof in under a second that nothing broke.

## 8. How to re-run

From the project root:

```
mvn test -Dtest=CreditScoreCheckerTest
```
