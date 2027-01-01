# Measurement log

One row per measurement: this log is the data set for chapter 5 of the thesis.
Always record the commit, so that every number stays reproducible.

Commands: `mvn verify` (coverage, report in `target/site/jacoco`) and
`mvn -Pmutation verify` (mutation testing, report in `target/pit-reports`).
PIT scope: classes and tests in the `io.github.manuel98j.banking.domain`
package, with the operators PIT activates by default: `pom.xml` configures none,
so this is not the `DEFAULTS` group, which is a different set. From the second
measurement on, JaCoCo coverage merges unit and integration tests; the domain
figures below come almost entirely from the unit tests. Rows marked *experiment*
measure the suite of the experiment instead (`mvn clean -Pexperiment,mutation verify`,
see [experiment.md](experiment.md)), which tests the domain only.

Start every measurement from `mvn clean`: JaCoCo appends to its data file, so the
data of an earlier run, for instance of the experiment, would end up in the report.

Up to `fac260b` the branch coverage of the whole project depends on the day of the
run: `SubmitTransferIT` used the system clock, and on a closing day its submissions
take one more branch of `BusinessCalendar.executionDate` (160/180 instead of
159/180). Its clock is now fixed on a business day.

| Date | Commit | Tests | Line coverage, JaCoCo | Branch coverage, JaCoCo | Mutants | Killed | Survived | No coverage | Mutation score | PIT duration | Notes |
|---|---|---|---|---|---|---|---|---|---|---|---|
| 2026-11-26 | `ec2451b` | 70 | 92.3% model · 93.7% rules | 84.6% model · 87.5% rules | 231 | 175 | 35 | 21 | 75.8% | ~6 s | Initial skeleton; killed includes 1 timed-out mutant. **Not the baseline of the experiment**: the starting suite for chapter 5 must be built with the method stated in the thesis. |
| 2026-11-26 | `b3125e2` | 76 unit + 10 integration | 95.5% model · 93.7% rules | 85.6% model · 87.5% rules | 237 | 186 | 36 | 15 | 78.5% | ~6 s | JPA persistence with optimistic locking. New domain code: `restore`, `version`, `TransferStatus.countsTowardsDailyLimit`. Line coverage of the whole project 96.5% (unit and integration merged). Killed includes 1 timed-out mutant. |
| 2026-12-04 | `51078e8` | 111 unit + 17 integration | 96.4% model · 95.0% rules | 86.1% model · 89.6% rules | 258 | 211 | 37 | 10 | 81.8% | ~6 s | Cancellation, daily execution and account blocking. New domain code: `TransferSettlement` (18 mutants, all killed) and `Transfer.isDueOn` (3 mutants, all killed). Line coverage of the whole project 97.6%. Killed includes 1 timed-out mutant. The tests of the new code were written with mutation testing in mind, so they are not representative of an ordinary suite. |
| 2026-12-05 | `65b6931` | 47, *experiment*, step 1 only | 80.3% model · 91.7% rules | 75.9% model · 81.3% rules | 258 | 168 | 54 | 36 | 65.1% | ~4 s | Tests from the requirements only. Measured after the starting suite below had been frozen and measured. Production code as in `5f23a1f`. |
| 2026-12-05 | `8a6bb84` | 82, *experiment* | 100% model · 100% rules | 100% model · 100% rules | 258 | 208 | 50 | 0 | 80.6% | ~4 s | **Starting suite of the experiment**: tests from the requirements plus the tests added until full line and branch coverage. Production code as in `5f23a1f`, where the regular suite kills 211 mutants (37 survived, 10 not covered). |
| 2026-12-05 | `dca7b9f` | 104, *experiment*, revised | 100% model · 100% rules | 100% model · 100% rules | 258 | 255 | 3 | 0 | 98.8% | ~4 s | **Revised suite** (step 4): 22 tests added and 4 changed, driven by the survivors of the starting suite. The 3 survivors are the equivalent mutants found in step 3. Production code as in `5f23a1f`. |
| 2026-12-07 | `46e2301` | 122 unit + 17 integration | 96.4% model · 95.0% rules | 86.1% model · 89.6% rules | 258 | 211 | 37 | 10 | 81.8% | ~6 s | Code described in the thesis. Since `51078e8`: SEPA countries aligned with EPC409-09 v8.0 (`5f23a1f`), configurable additional closing days (`b1ac5d0`), every API error as RFC 9457 problem details (`46e2301`); domain coverage and mutants unchanged. Whole project, unit and integration merged: lines 597/611 (97.7%), branches 159/180 (88.3%). Of the 10 mutants with no coverage, 8 are on lines no test runs and 2 on lines reached only by tests outside the domain. Killed includes 1 timed-out mutant. |
| 2027-01-01 | `f7b7210` | 126 unit + 17 integration | 96.4% model · 95.0% rules | 86.1% model · 89.6% rules | 258 | 211 | 37 | 10 | 81.8% | ~6 s | Since `46e2301`, the code described in the thesis: fixed clock in `SubmitTransferIT` (`6ee1dbb`); transfer requests with oversized amounts or null characters rejected with 400 (`f7b7210`), four new tests. The domain is unchanged, and so are its coverage and mutants. Whole project, unit and integration merged: lines 597/611 (97.7%), branches 159/180 (88.3%), measured on a closing day. Killed includes 1 timed-out mutant. |

The replication of the experiment on Joda-Money, a project outside this repository, is
recorded in [replication.md](replication.md).

## First measurement: where mutants survive

Survivors by operator: `ConditionalsBoundaryMutator` 11, `MathMutator` 11,
`VoidMethodCallMutator` 5, `BooleanTrueReturnValsMutator` 3, others 5.

- **Unchecked boundaries**: the tests do not check values exactly at the limit
  (amount equal to the limit, submission at the cut-off time, minimum and
  maximum IBAN length). These are the cases foreseen in the thesis outline.
- **Arithmetic**: the Easter calculation is checked on four years only, and
  some mutations give the same result in those years.
- **Uncovered mutants**: getters and defensive checks never exercised by the
  domain tests.

## Manual mutants outside PIT's scope

PIT mutates the domain only. While adding persistence, and again while adding
cancellation and execution, defects were injected by hand into the adapters, run
against the integration tests and then reverted.

| Defect injected | Outcome |
|---|---|
| `TransactionalSubmitTransferUseCase` calls the service without a transaction | **Survived** the first version of the integration tests, although every line of the class was covered: no test made a submission fail after the debit. Killed by `SubmitTransferIT.aFailureAfterTheDebitRollsTheDebitBack`, added for this reason (balance 899.50 instead of 1000.00). |
| `@Version` removed from `AccountEntity` | Killed, but for an unrelated reason: the `version` column is `NOT NULL`, so storing a new account fails while the tests prepare their data. The concurrency assertion is never reached. |
| `TransactionalExecuteTransferUseCase` calls the service without a transaction | Killed by `TransferLifecycleIT.aFailureDuringTheExecutionRollsTheCreditBack` (creditor balance 300.00 instead of 200.00). The test with a simulated failure was written together with the decorator. |
| `TransactionalCancelTransferUseCase` calls the service without a transaction | Killed by `TransferLifecycleIT.aFailureDuringTheCancellationRollsTheRefundBack` (debtor balance 1000.00 instead of 899.50). |
