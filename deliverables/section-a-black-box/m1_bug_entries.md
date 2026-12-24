# M1 bug entries (for the shared bug log)

Severity is M1's proposal.

| Bug ID | Summary | Spec rule | Steps | Expected | Actual | Severity | Found by |
|---|---|---|---|---|---|---|---|
| M1-01 | Unverified account can deposit | Unverified: no deposits or withdrawals | Unverified account, balance 2425: deposit(794) | Rejected | Accepted, balance 3219 | High | BB-08 |
| M1-02 | Unverified account can withdraw | Unverified: no deposits or withdrawals | Unverified account, balance 3663: withdraw(455) | Rejected | Accepted, balance 3208 | High | BB-17 |
| M1-03 | Unverified account can transfer | Derived: Unverified has no money movement | Unverified source, balance 1257; Verified target, balance 500: transfer(579), limit 1000 | Rejected | Money moved, balances 678 / 1079 | High | BB-21 |
| M1-04 | NaN amount corrupts balances in deposit, withdraw and transfer | Amounts must be valid positive numbers | deposit, withdraw or transfer with Double.NaN on a Verified account | Rejected | Accepted, balance becomes NaN | High | BB-09, BB-32, BB-33 |
| M1-05 | No daily transfer limit | Max $1,000.00 per transaction and per day | Verified source, balance 3790, via ClientController: transfer 731 twice | 2nd rejected | Both accepted | High | BB-20 |
| M1-06 | Wrong amount format in transfer error | Message ends `($1,000.00)` | Verified source, balance 4136, via ClientController: transfer 1425 | `($1,000.00)` | `($1000.0)` | Low | BB-31 |
