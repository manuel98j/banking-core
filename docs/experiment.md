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

The full list of survivors, classified in step 3, is in
[experiment-survivors.md](experiment-survivors.md).

## Step 3: classification of the survivors (2026-12-05)

Each survivor was assigned to the rule it belongs to and to one cause. The
definitions of the causes and the full list are in
[experiment-survivors.md](experiment-survivors.md).

| Rule | Boundary value not tested | Input breaking more than one rule | Outcome not checked | Case not tried | Equivalent | False survivor | Total |
|---|---|---|---|---|---|---|---|
| R1 IBAN | 4 | 3 | | | 1 | 2 | 10 |
| R2 amounts and currency | | | | 4 | | | 4 |
| R3 valid transfer | 3 | | | | | | 3 |
| R4 no overdraft | | | | 1 | | | 1 |
| R6 limits | 1 | | | | | | 1 |
| R7 fees | 1 | | | | | | 1 |
| R9 business days (Easter) | | | | 14 | | | 14 |
| R10 interest | 4 | | | | | | 4 |
| R11 life cycle | | | | 1 | | | 1 |
| RF7, RF8 execution | | | 2 | 3 | | | 5 |
| no rule | 1 | | 3 | | 2 | | 6 |
| **Total** | **14** | **3** | **5** | **23** | **3** | **2** | **50** |

No survivor belongs to R5 (blocked account) or R8 (cut-off time).

**Verification.** In a copy of the project, a candidate test was written for each
survivor judged killable: 31 tests, because one test can kill several mutants
(three years of Easter kill all fourteen in the Easter calculation). With them PIT
kills 255 of the 258 mutants: all but the three equivalents. The two false
survivors were applied by hand and the starting suite run in a new JVM: 28 and 5
tests fail. The candidate tests are not part of the suite; step 4 brings the
revision into it.

**Adjusted figures.** Leaving out the 3 equivalents, the starting suite kills 208
of 255 mutants (81.6%); counting the 2 false survivors as killed, 210 of 255
(82.4%).

Findings:

- **Cases not tried come first.** 23 of the 50 survivors need an input, a path
  or a method that no test uses, although every line and branch is covered.
  Fourteen are in the Easter calculation, checked for one year only; two of them
  can only be killed with a year of another century, because some terms of the
  formula do not change within a century.
- **Boundary values** account for 14 survivors, as expected from a method that
  does not apply boundary value analysis.
- **A boundary that no mutant models.** R8 includes the cut-off time, but the
  comparison is a call to `isAfter`, which the default operators can only negate.
  Replacing it by hand with `isBefore`, so that a transfer submitted at 16:00 is
  no longer executed the same day, leaves all 82 tests of the starting suite
  green, and the 113 unit tests of the regular suite too.
- **False survivors.** PIT reports two mutants as survived that a normal run of
  the suite detects. Together with the previous point, this shows that the
  mutation score can underestimate a suite as well as overestimate it.

## Step 4: revision of the tests

Method, fixed before writing the tests:

1. **Driven by the survivors only.** The suite changes only where step 3 found a
   killable survivor, with the smallest change its cause calls for:
   - boundary value not tested: a new test with the value at the edge, checking
     the outcome the rule states;
   - input breaking more than one rule: a new test whose input breaks that rule
     only;
   - outcome not checked: the missing assertion, added to an existing test that
     exercises the code, or a new test if none fits. For the two `toString`
     survivors the outcome is the error message, which the API returns to the
     client, so the revision checks the data the message carries;
   - case not tried: a new test with the missing input, path or method;
   - false survivor: no change, because a normal run already detects the defect;
   - equivalent: no change.
2. **One test, several survivors.** A test may kill several survivors when they
   need the same input, for example three years of Easter or the operations
   between different currencies.
3. **Independent expected values.** Expected values come from the rules or from
   sources independent of the code under test: example IBANs of the IBAN
   registry, IBANs built with mod-97 arithmetic written separately, Easter dates
   computed with another algorithm and checked against known dates.
4. **Placement.** New tests go at the end of the existing test classes, under a
   comment. The diff of the revision shows every change.
5. **Measurement** as in step 2, recording the tests added and changed and the
   time PIT takes.

Defects that no mutant represents are outside this method by construction: the
defect injected by hand on the cut-off time (step 3) is run again after the
revision.

## Second measurement (2026-12-05)

Same production code and same 258 mutants as the first measurement. The
revised suite is the one of commit `dca7b9f`.

| Suite | Tests | Line coverage | Branch coverage | Killed | Survived | No coverage | Mutation score |
|---|---|---|---|---|---|---|---|
| Starting suite, step 1 only | 47 | 84.3% | 77.6% | 168 | 54 | 36 | 65.1% |
| Starting suite (steps 1 and 2) | 82 | 100% | 100% | 208 | 50 | 0 | 80.6% |
| **Revised suite** (step 4) | **104** | **100%** | **100%** | **255** | **3** | **0** | **98.8%** |

The three survivors are the equivalent mutants of step 3, so the revised suite
kills every mutant that can be killed. PIT took about 4 seconds, as before; the
whole experiment build about 10 seconds.

Cost of the revision, by cause of the survivors:

| Cause | Survivors | Change |
|---|---|---|
| Boundary value not tested | 14 | 13 new tests |
| Input breaking more than one rule | 3 | 3 new tests |
| Outcome not checked | 5 | 5 assertions added to 4 existing tests |
| Case not tried | 23 | 6 new tests (one of them, Easter in three years, kills 14 mutants) |
| False survivor | 2 | no change: killed under PIT by two of the new tests above |
| Equivalent | 3 | no change |
| **Total** | **50** | **22 new tests, 4 changed** |

The revision adds 171 lines to the suite and changes 4. Completing coverage in
step 2 had taken 35 tests to raise the mutation score by 15.5 points; the
revision takes 22 to raise it by 18.2 and leaves no killable mutant.

The two false survivors are now killed under PIT because two new tests build
IBANs that reveal them inside the test method: the synthetic IBAN of 34
characters contains a 9, the Italian one of 26 characters has valid check
digits.

The defect injected by hand on the cut-off time still goes unnoticed: all 104
tests pass. A revision driven by the survivors cannot find it, because no mutant
represents it.

## Replication on an open-source project

The analysis was repeated on Joda-Money v2.0.3: measurement, a sample of 40
survivors classified with the same causes, and the same kind of verification.
Results in [replication.md](replication.md).
