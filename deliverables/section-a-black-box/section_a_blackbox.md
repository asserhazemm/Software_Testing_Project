# Section A: Black-Box Testing

**Method:** expected results come from the specification; the code is run unchanged. JUnit 5 (`AccountTest.java`).
**Test data:** boundary values are fixed; other values are random with seed 1391.
**Result:** 39 tests, 31 passed, **8 failed**. Every failure is a spec-vs-code mismatch (see `m1_bug_entries.md`). These 8 failures are expected: they make `mvn test` exit with an error on purpose, and each one maps to a bug in the log (BB-08, 09, 17, 20, 21, 31, 32, 33).

## 1. Equivalence partitioning

| Input | Partition | Valid? | Representative | Tests |
|---|---|---|---|---|
| Deposit amount | amount > 0 | Valid | 3 | BB-01 |
| Deposit amount | amount <= 0 | Invalid | 0, -637 | BB-03, BB-05 |
| Deposit amount | not a number | Invalid | NaN | BB-09 |
| Withdraw amount | not a number | Invalid | NaN | BB-32 |
| Transfer amount | not a number | Invalid | NaN | BB-33 |
| Withdraw amount | 0 < amount <= balance | Valid | 171 | BB-10 |
| Withdraw amount | amount <= 0 | Invalid | 0, -558 | BB-13, BB-14 |
| Withdraw amount | amount > balance | Invalid | balance + 0.01 | BB-12 |
| Transfer amount | 0 < amount <= min(balance, limit) | Valid | 1000 | BB-18 |
| Transfer amount | amount <= 0 | Invalid | 0, -0.01 | BB-24, BB-25 |
| Transfer amount | amount > limit | Invalid | 1000.01 | BB-19 |
| Transfer amount | amount > balance | Invalid | balance + 0.01 | BB-28 |
| Target account | open account | Valid | Verified | BB-18 |
| Target account | Closed or missing | Invalid | Closed, null | BB-22, BB-23 |
| Target account | Suspended | Valid (it may receive deposits) | Suspended | BB-39 |
| Source status | Verified | Valid for all actions | | BB-01, BB-10, BB-18 |
| Source status | Suspended | Deposit only | | BB-07, BB-15, BB-29 |
| Source status | Closed | Invalid | | BB-06, BB-16, BB-30 |
| Source status | Unverified | Invalid | | BB-08, BB-17, BB-21 |

## 2. Boundary value analysis

| Boundary | Just below | On | Just above | Tests |
|---|---|---|---|---|
| Deposit minimum (0) | -0.01 reject | 0 reject | 0.01 accept | BB-04, BB-03, BB-02 |
| Withdraw minimum (0) | -0.01 reject | 0 reject | 0.01 accept | BB-34, BB-13, BB-35 |
| Withdraw maximum (balance) | balance - 0.01 accept | balance accept | balance + 0.01 reject | BB-36, BB-11, BB-12 |
| Transfer minimum (0) | -0.01 reject | 0 reject | 0.01 accept | BB-25, BB-24, BB-26 |
| Transfer maximum (limit 1000) | 999.99 accept | 1000 accept | 1000.01 reject | BB-37, BB-18, BB-19 |
| Transfer maximum (balance) | balance - 0.01 accept | balance accept | balance + 0.01 reject | BB-38, BB-27, BB-28 |

## 3. Test cases and results

| ID | Precondition | Input | Expected | Actual | Pass/Fail |
|---|---|---|---|---|---|
| BB-01 | Verified, balance 2272 | `deposit(3)` | true, balance 2275 | Same as expected | Pass |
| BB-02 | Verified, balance 4768 | `deposit(0.01)` | true, balance 4768.01 | Same as expected | Pass |
| BB-03 | Verified, balance 4112 | `deposit(0)` | false, balance unchanged | Same as expected | Pass |
| BB-04 | Verified, balance 1910 | `deposit(-0.01)` | false, balance unchanged | Same as expected | Pass |
| BB-05 | Verified, balance 1453 | `deposit(-637)` | false, balance unchanged | Same as expected | Pass |
| BB-06 | Closed, balance 672 | `deposit(92)` | false, balance unchanged | Same as expected | Pass |
| BB-07 | Suspended, balance 1627 | `deposit(567)` | true, balance 2194 | Same as expected | Pass |
| BB-08 | Unverified, balance 2425 | `deposit(794)` | false, balance unchanged | true, balance 3219 | **Fail** |
| BB-09 | Verified, balance 4833 | `deposit(Double.NaN)` | false, balance unchanged | true, balance NaN | **Fail** |
| BB-10 | Verified, balance 2152 | `withdraw(171)` | true, balance 1981 | Same as expected | Pass |
| BB-11 | Verified, balance 185 | `withdraw(185)` | true, balance 0 | Same as expected | Pass |
| BB-12 | Verified, balance 4390 | `withdraw(4390.01)` | false, balance unchanged | Same as expected | Pass |
| BB-13 | Verified, balance 4890 | `withdraw(0)` | false, balance unchanged | Same as expected | Pass |
| BB-14 | Verified, balance 3448 | `withdraw(-558)` | false, balance unchanged | Same as expected | Pass |
| BB-15 | Suspended, balance 3211 | `withdraw(457)` | false, balance unchanged | Same as expected | Pass |
| BB-16 | Closed, balance 3229 | `withdraw(762)` | false, balance unchanged | Same as expected | Pass |
| BB-17 | Unverified, balance 3663 | `withdraw(455)` | false, balance unchanged | true, balance 3208 | **Fail** |
| BB-18 | Verified, balance 3615; target Verified 500, limit 1000 | `transfer(1000)` | true, balances 2615 / 1500 | Same as expected | Pass |
| BB-19 | Verified, balance 2046; target Verified 500, limit 1000 | `transfer(1000.01)` | false, balances unchanged | Same as expected | Pass |
| BB-20 | Verified, balance 3790; target Verified 500, limit 1000 | `transfer(731) twice` | 1st succeeds, 2nd rejected | Both succeed | **Fail** |
| BB-21 | Unverified, balance 1257; target Verified 500, limit 1000 | `transfer(579)` | false, balances unchanged | true, balances 678 / 1079 | **Fail** |
| BB-22 | Verified, balance 3685; target Closed 500 | `transfer(164)` | false, balances unchanged | Same as expected | Pass |
| BB-23 | Verified, balance 2806; target null | `transfer(690)` | false, balances unchanged | Same as expected | Pass |
| BB-24 | Verified, balance 829; target Verified 500, limit 1000 | `transfer(0)` | false, balances unchanged | Same as expected | Pass |
| BB-25 | Verified, balance 4303; target Verified 500, limit 1000 | `transfer(-0.01)` | false, balances unchanged | Same as expected | Pass |
| BB-26 | Verified, balance 1679; target Verified 500, limit 1000 | `transfer(0.01)` | true, balances 1678.99 / 500.01 | Same as expected | Pass |
| BB-27 | Verified, balance 794; target Verified 500, limit 1000 | `transfer(794)` | true, balances 0 / 1294 | Same as expected | Pass |
| BB-28 | Verified, balance 578; target Verified 500, limit 1000 | `transfer(578.01)` | false, balances unchanged | Same as expected | Pass |
| BB-29 | Suspended, balance 1023; target Verified 500, limit 1000 | `transfer(745)` | false, balances unchanged | Same as expected | Pass |
| BB-30 | Closed, balance 3232; target Verified 500, limit 1000 | `transfer(774)` | false, balances unchanged | Same as expected | Pass |
| BB-31 | Verified, balance 4136; target Verified 500, limit 1000 | `transfer(1425)` | Message ends `($1,000.00)` | Message ends `($1000.0)` | **Fail** |
| BB-32 | Verified, balance 973 | `withdraw(Double.NaN)` | false, balance unchanged | true, balance NaN | **Fail** |
| BB-33 | Verified, balance 837; target Verified 500, limit 1000 | `transfer(Double.NaN)` | false, balances unchanged | true, balances NaN / NaN | **Fail** |
| BB-34 | Verified, balance 3157 | `withdraw(-0.01)` | false, balance unchanged | Same as expected | Pass |
| BB-35 | Verified, balance 3532 | `withdraw(0.01)` | true, balance 3531.99 | Same as expected | Pass |
| BB-36 | Verified, balance 4259 | `withdraw(4258.99)` | true, balance 0.01 | Same as expected | Pass |
| BB-37 | Verified, balance 3315; target Verified 500, limit 1000 | `transfer(999.99)` | true, balances 2315.01 / 1499.99 | Same as expected | Pass |
| BB-38 | Verified, balance 796; target Verified 500, limit 1000 | `transfer(795.99)` | true, balances 0.01 / 1295.99 | Same as expected | Pass |
| BB-39 | Verified, balance 1322; target Suspended 500, limit 1000 | `transfer(632)` | true, balances 690 / 1132 | Same as expected | Pass |

## 4. Assumptions

- **Account version:** tests target the `Account` class in `BankingSystemCodePackage.java` (3-argument constructor with `accountNumber`), not the older 2-argument sample snippet in the brief.
- **Unverified transfer (BB-21):** the guidelines forbid deposits and withdrawals in Unverified but do not mention transfer. We treat it as a derived requirement, because a transfer takes money out of the source account.
- **Suspended target (BB-39):** a Suspended account may receive deposits, so it may receive a transfer.
- **Suspended deposit (BB-07):** a Suspended account may deposit. The dashboard rules enable Deposit when Suspended, but the lifecycle section calls Suspended "view-only". To be confirmed with the TA (affects BB-07).
