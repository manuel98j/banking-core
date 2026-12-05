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

## Measurements

Recorded in [measurements.md](measurements.md), together with those of the regular
suite.
