# Measurement log

One row per measurement: this log is the data set for chapter 5 of the thesis.
Always record the commit, so that every number stays reproducible.

Commands: `mvn verify` (coverage, report in `target/site/jacoco`) and
`mvn -Pmutation verify` (mutation testing, report in `target/pit-reports`).
PIT scope: classes and tests in the `io.github.manuel98j.banking.domain`
package, default mutation operators (`DEFAULTS`).

| Date | Commit | Tests | Line coverage, JaCoCo | Branch coverage, JaCoCo | Mutants | Killed | Survived | No coverage | Mutation score | PIT duration | Notes |
|---|---|---|---|---|---|---|---|---|---|---|---|
| 2026-11-26 | `ec2451b` | 70 | 92.3% model · 93.7% rules | 84.6% model · 87.5% rules | 231 | 175 | 35 | 21 | 75.8% | ~6 s | Initial skeleton; killed includes 1 timed-out mutant. **Not the baseline of the experiment**: the starting suite for chapter 5 must be built with the method stated in the thesis. |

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
