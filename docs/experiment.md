# Experiment of chapter 5

The thesis asks how far code coverage tells how good a test suite is at detecting
defects. The experiment answers on the domain of this project, the classes PIT
mutates.

## Why a separate suite

The regular suite in `src/test/java` grew with the code, and from the persistence
work on its tests were written knowing that PIT would measure them. Taking it as
the starting point would hide what the experiment wants to observe. The experiment
therefore uses a suite of its own, in `src/experiment/java`, built with the method
below and then changed only in the steps the thesis describes.

## Steps

1. Starting suite, built to maximise coverage with the method below.
2. First measurement: line and branch coverage (JaCoCo) and mutation score (PIT).
3. Analysis of the surviving mutants, classified by rule (R1–R11 of chapter 2)
   and by cause: weak assertion, boundary not tested, equivalent mutant.
4. Revision of the tests and new measurement, recording how many tests were
   added and how long the analysis takes.

## Method of the starting suite

Scope: the public API of `domain.model` and `domain.rules`.

1. **Tests from the requirements.** For each functional requirement (RF1–RF10)
   and rule (R1–R11) of chapter 2 that the domain implements, one test for each
   class of inputs with a different outcome: the valid case and each kind of
   invalid case the requirement names. Each class is represented by a typical
   value of the case study, for example 1,000 € for an ordinary transfer and
   20,000 € for one above the per-transaction limit of 15,000 €. Values at the
   edges of the classes are not sought on purpose: boundary value analysis is not
   applied.
2. **Completion driven by coverage.** JaCoCo is run and one test is added for
   each line or branch still not covered, until line and branch coverage of
   `domain.model` and `domain.rules` reach 100%. These tests are grouped at the
   end of each test class, under a comment.
3. **Assertions.** Each test checks the outcome stated for its class: the value
   returned, the resulting state, or the type of the exception thrown. Exception
   messages are not checked.
4. **Parameters.** The rules are configured with the values of the case study
   (`application.yml`): limits of 15,000 € and 30,000 €, SEPA fee of 0.50 €,
   non-SEPA fee of 0.15% between 5 € and 50 €, cut-off time 16:00. Interest has no
   configured rate: the tests use 1% gross and a 26% withholding tax.
5. **Independence.** The tests are written from the requirements and the code,
   not copied from the regular suite. PIT is not run while the suite is being
   built: its first run is the first measurement, and the suite does not change
   in between.

## Commands

```bash
mvn clean -Pexperiment verify            # experiment suite, JaCoCo on the domain only
mvn clean -Pexperiment,mutation verify   # the same, plus PIT
```

`clean` is needed: JaCoCo appends to its data file and the compiled classes of the
regular suite would otherwise stay in `target/test-classes`. Reports in
`target/site/jacoco` and `target/pit-reports`. The experiment profile enforces no
threshold: the figures are recorded, not checked.

## First measurement (2026-12-05)

Same production code as commit `5f23a1f`; 258 mutants with PIT's default
operators. The suite of step 1 is the one of commit `65b6931`, the starting
suite the one of commit `8a6bb84`; the rows are also in
[measurements.md](measurements.md). Line coverage as computed by PIT on the tests
it runs (the domain tests); branch coverage from JaCoCo on `domain.model` and
`domain.rules`.

| Suite | Tests | Line coverage | Branch coverage | Killed | Survived | No coverage | Mutation score |
|---|---|---|---|---|---|---|---|
| Starting suite, step 1 only (tests from the requirements) | 47 | 290/344 (84.3%) | 121/156 (77.6%) | 168 | 54 | 36 | 65.1% |
| **Starting suite** (steps 1 and 2) | **82** | **344/344 (100%)** | **156/156 (100%)** | **208** | **50** | **0** | **80.6%** |
| Regular suite, domain tests only, for comparison | 83 | 326/344 (94.8%) | — | 211 | 37 | 10 | 81.8% |

Step 1 was measured with PIT only after the starting suite had been frozen and
measured, so it could not influence step 2. PIT took about 4 seconds in both runs.

Survivors of the starting suite by class: `BusinessCalendar` 14, `Iban` 13,
`Money` 10, `TransferSettlement` 5, `InterestCalculator` 4, `Transfer` 2,
`Account` 1, `TransferStatus` 1; none in `FeeCalculator` and `LimitPolicy`.
By operator: `MathMutator` 15 (14 of them in the Easter calculation),
`ConditionalsBoundaryMutator` 15, `VoidMethodCallMutator` 8, return value
mutators 11, `NegateConditionalsMutator` 1.

First observations, before the classification of step 3:

- **Covered but not checked.** Full coverage leaves 50 mutants alive, more than
  the regular suite of almost the same size and lower coverage (37 survivors,
  plus 10 mutants it does not cover).
- **Boundaries.** Boundary values of amounts, IBAN length and characters, the
  140-character remittance information and the interest parameters are not
  tested, as the method prescribes; the limits of R6 show up in `Money`, not in
  `LimitPolicy`, because the comparison lives there.
- **Assertions on the exception type only.** The IBANs used to test the
  structure fail the check digit verification too, which throws the same
  exception: the checks on the country code, on the characters of the check
  digits and on the length for the country can be disabled without any test
  failing.
- **One example per class.** Easter is checked for one year only; the currency
  check is tested on `plus` only, the positive amount on debits only, the
  accounts given to the settlement on cancellation only and the due date on the
  execution towards another bank only; the account returned by an execution is
  never checked.
- **Equivalent candidates.** The capacity of the `StringBuilder` in the check
  digit calculation and the hash codes replaced by a constant need a closer look.

The full list of survivors is in `target/pit-reports` after running the
experiment profile.
