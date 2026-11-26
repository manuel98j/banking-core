# Measurement log

One row per measurement: this log is the data set for chapter 5 of the thesis.
Always record the commit, so that every number stays reproducible.

Commands: `mvn verify` (coverage, report in `target/site/jacoco`) and
`mvn -Pmutation verify` (mutation testing, report in `target/pit-reports`).
PIT scope: classes and tests in the `io.github.manuel98j.banking.domain`
package, default mutation operators (`DEFAULTS`).

| Date | Commit | Tests | Line coverage, JaCoCo | Branch coverage, JaCoCo | Mutants | Killed | Survived | No coverage | Mutation score | PIT duration | Notes |
|---|---|---|---|---|---|---|---|---|---|---|---|
