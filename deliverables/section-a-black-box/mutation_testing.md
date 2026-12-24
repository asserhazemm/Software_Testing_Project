# Mutation Testing (Tasks 1-4)

**Target:** class `Account`, methods `deposit()` and `withdraw()`, in `BankingSystemCodePackage.java`.
**Suite:** `AccountMutationTest.java`. Values are random with seed 1391; boundary values are fixed.

**IDs:** `MUT-Txx` are the test cases of this suite (team prefix MUT, T for test). `MUT-xx` are the mutants.

## Task 1: Original test suite (all pass on the original code)

| ID | Precondition | Input | Expected result, balance | Actual | Pass/Fail |
|---|---|---|---|---|---|
| MUT-T01 | Verified, 1391 | deposit(827) | true, 2218 | true, 2218 | Pass |
| MUT-T02 | Verified, 1391 | withdraw(452) | true, 939 | true, 939 | Pass |
| MUT-T03 | Verified, 1391 | deposit(0) | false, 1391 | false, 1391 | Pass |
| MUT-T04 | Verified, 1391 | deposit(-201) | false, 1391 | false, 1391 | Pass |
| MUT-T05 | Verified, 1391 | withdraw(1714) | false, 1391 | false, 1391 | Pass |
| MUT-T06 | Suspended, 1391 | withdraw(955) | false, 1391 | false, 1391 | Pass |
| MUT-T07 | Closed, 1391 | deposit(78) | false, 1391 | false, 1391 | Pass |
| MUT-T08 | Closed, 1391 | withdraw(704) | false, 1391 | false, 1391 | Pass |
| MUT-T09 | Verified, 1391 | withdraw(1391) | true, 0 | true, 0 | Pass |

## Task 2: Mutants

Each mutant is a copy of the file in `mutants/MUT-xx/` with one changed line.

| ID | Method | Original statement | Mutated statement | Defect | Detecting input |
|---|---|---|---|---|---|
| MUT-01 | deposit() | `if (status.equals("Closed") \|\| amount <= 0) {` | `if (status.equals("Closed") \|\| amount < 0) {` | Zero deposit accepted | deposit(0) |
| MUT-02 | deposit() | `if (status.equals("Closed") \|\| amount <= 0) {` | `if (amount <= 0) {` | Closed account accepts money | Closed, deposit(78) |
| MUT-03 | deposit() | `balance += amount;` | `balance -= amount;` | Deposit subtracts | deposit(827) |
| MUT-04 | withdraw() | `if (amount > balance) {` | `if (amount >= balance) {` | Cannot withdraw the full balance | withdraw(1391) |
| MUT-05 | withdraw() | `if (status.equals("Closed") \|\| status.equals("Suspended") \|\| amount <= 0) {` | `if (status.equals("Closed") \|\| amount <= 0) {` | Suspended account can withdraw | Suspended, withdraw(955) |
| MUT-06 | withdraw() | `balance -= amount;` | `balance += amount;` | Withdrawal adds money (the same line also exists in `transfer()`, which is not mutated) | withdraw(452) |
| MUT-07 | withdraw() | `if (status.equals("Closed") \|\| status.equals("Suspended") \|\| amount <= 0) {` | `if (status.equals("Closed") \|\| status.equals("Suspended") \|\| amount < 0) {` | Zero withdrawal accepted | withdraw(0) |

## Task 3: Kill the mutants

Full output of every run: `mutation_run_log.txt`.

| Mutant | Test input | Original result | Mutant result | Outcome |
|---|---|---|---|---|
| MUT-01 | MUT-T03 deposit(0) | false, 1391 | true, 1391 | Killed |
| MUT-02 | MUT-T07 Closed deposit(78) | false, 1391 | true, 1469 | Killed |
| MUT-03 | MUT-T01 deposit(827) | true, 2218 | true, 564 | Killed |
| MUT-04 | MUT-T09 withdraw(1391) | true, 0 | false, 1391 | Killed |
| MUT-05 | MUT-T06 Suspended withdraw(955) | false, 1391 | true, 436 | Killed |
| MUT-06 | MUT-T02, MUT-T09 | true, 939 / true, 0 | true, 1843 / true, 2782 | Killed |
| MUT-07 | MUT-T01 to MUT-T09 | all pass | all pass | **Survived** |
| MUT-07 | MUT-T10 withdraw(0) (added test, see below) | false, 1391 | true, 1391 | Killed |

### Test added after the first run

MUT-07 survived because the required case list has a zero deposit but no zero withdrawal. It is not equivalent: withdraw(0) returns `false` on the original and `true` on the mutant. So we added this test:

| ID | Precondition | Input | Expected result, balance | Actual | Pass/Fail |
|---|---|---|---|---|---|
| MUT-T10 | Verified, 1391 | withdraw(0) | false, 1391 | false, 1391 | Pass |

## Task 4: Mutation score

Mutation Score = 100 x Killed / (Total - Equivalent)

| Run | Suite | Killed | Total | Equivalent | Score |
|---|---|---|---|---|---|
| First | MUT-T01 to MUT-T09 | 6 | 7 | 0 | 85.7% |
| Final | MUT-T01 to MUT-T10 | 7 | 7 | 0 | 100% |
