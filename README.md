# banking-core

Case study for the bachelor's thesis *Progettazione di un sistema Java e
valutazione dell'adeguatezza dei test mediante mutation testing* (design of a Java
system and evaluation of test adequacy through mutation testing), Computer and
Automation Engineering (L-8), eCampus University.

A back end for current accounts and credit transfers. The domain was chosen
because it is rich in rules, thresholds and calculations, which makes it a good
fit for measuring how many defects the tests actually detect.

**Scope.** Out of scope: authentication, advanced security, real payments. The
rules are based on public standards or are configurable parameters defined for
the thesis (`src/main/resources/application.yml`), with no reference to the
systems of real banks.

## Requirements and commands

JDK 21, Maven 3.9 and Docker. Docker is needed by the integration tests and by the
local run, which start PostgreSQL in a container with Testcontainers. If your
default JDK is a different version:

```bash
export JAVA_HOME=$(/usr/libexec/java_home -v 21)
```

| Command | What it does |
|---|---|
| `mvn test` | unit tests only (`*Test`): no Docker, a few seconds |
| `mvn verify` | unit and integration tests (`*IT`, PostgreSQL in a container), JaCoCo report of both in `target/site/jacoco`, line coverage threshold |
| `mvn -Pmutation verify` | same as above, plus mutation testing with PIT: report in `target/pit-reports`, mutation score threshold |
| `mvn clean -Pexperiment,mutation verify` | the experiment of chapter 5: runs the suite in `src/experiment/java` instead of the regular one, coverage and mutation score of the domain, no thresholds ([docs/experiment.md](docs/experiment.md)) |
| `mvn spring-boot:test-run` | starts the application on port 8080 with PostgreSQL in a container and two demo accounts |

To run against an existing PostgreSQL instead, set `SPRING_DATASOURCE_URL`,
`SPRING_DATASOURCE_USERNAME` and `SPRING_DATASOURCE_PASSWORD` and use
`mvn spring-boot:run`. Flyway creates the schema at startup.

Example requests with the demo accounts of `mvn spring-boot:test-run`:

```bash
curl -s -X POST localhost:8080/api/transfers -H 'Content-Type: application/json' \
  -d '{"debtorIban":"IT60X0542811101000000123456","creditorIban":"DE89370400440532013000","amount":"250.00","remittanceInfo":"Test"}'
curl -s -X POST localhost:8080/api/transfers/<id>/cancel
curl -s -X POST localhost:8080/api/accounts/DE89370400440532013000/block
```

## Use cases

| Use case | Actor | Entry point |
|---|---|---|
| Submit a transfer: limits, fee, execution date, debit of amount and fee | account holder | `POST /api/transfers` |
| Cancel a transfer not executed yet, with a full refund to the debtor | account holder | `POST /api/transfers/{id}/cancel` |
| Execute the transfers due today: an internal creditor is credited, or the transfer is rejected and refunded if the creditor's account is blocked; a transfer towards another bank is considered sent | scheduler | `banking.execution.cron`, weekdays at 16:30; TARGET closing days and those in `banking.additional-closing-days` are skipped |
| Block or unblock an account | back-office operator | `POST /api/accounts/{iban}/block`, `POST /api/accounts/{iban}/unblock` |

Nothing can be debited or credited on a blocked account, refunds included: a
cancellation is refused while the debtor's account is blocked, and a rejected
transfer whose debtor is blocked stays authorized until a later run can refund it.

## Structure

Hexagonal architecture: the domain does not depend on Spring, so unit tests are
fast and mutation testing focuses on the rules.

| Package | Contents |
|---|---|
| `domain.model` | `Iban`, `Money`, `Account`, `Transfer`, `TransferStatus` |
| `domain.rules` | `LimitPolicy`, `FeeCalculator`, `BusinessCalendar`, `InterestCalculator`, `TransferSettlement` |
| `domain.exception` | domain rule violations |
| `application` | inbound and outbound ports, one service per use case |
| `adapter.in.web` | REST API; every error, malformed requests included, as RFC 9457 problem details |
| `adapter.in.scheduler` | daily execution of due transfers |
| `adapter.out.persistence` | JPA entities, Spring Data repositories and the adapters that implement the outbound ports on PostgreSQL |
| `config` | the only place where the domain meets Spring, including the transactions around the use cases |

The database schema is versioned with Flyway in `src/main/resources/db/migration`;
Hibernate only validates it. The unit tests use in-memory repositories, which live
in the test sources.

## Consistency of balances

Every account carries a version, and the JPA adapter stores it with optimistic
locking: if two submissions debit the same account at the same time, only the
first one is stored and the other fails, so no debit is ever lost. The API answers
`409 Conflict` and the request can be retried. Since every transfer debits its
account, the same version also protects the daily limit check. The debit and the
new transfer are stored in one transaction, and so are the refund and the cancelled
transfer. The daily execution uses one transaction per transfer: if a transfer
fails, for example because one of its accounts changed at the same time, only that
transfer stays authorized and is tried again by the next run.

## Domain rules and sources

| Rule | Source |
|---|---|
| IBAN validation: structure, length by country, mod-97 check digits | ISO 13616, ISO 7064 |
| Remittance information of at most 140 characters | SEPA Credit Transfer scheme (European Payments Council) |
| List of SEPA countries | European Payments Council |
| Closing days: Saturday, Sunday, 1/1, Good Friday, Easter Monday, 1/5, 25 and 26/12 | TARGET closing days of T2, European Central Bank |
| Rounding to two decimals with `HALF_EVEN` | banker's rounding |
| Withholding tax on interest (parameter, 26% in Italy) | Italian tax law |
| Amount limits, fees, cut-off time, additional closing days, interest rate | parameters defined for the thesis |

## Measurements

Record the results of every measurement in [`docs/measurements.md`](docs/measurements.md).
The pipeline in `.github/workflows/ci.yml` runs unit and integration tests with
coverage on every push, then mutation testing, and fails if either of the
thresholds defined in `pom.xml` is not met.

## Experiment

The experiment of chapter 5 is complete. Method, measurements and findings are in
[`docs/experiment.md`](docs/experiment.md); the survivors of the starting suite,
classified by rule and cause, in [`docs/experiment-survivors.md`](docs/experiment-survivors.md);
the replication on Joda-Money in [`docs/replication.md`](docs/replication.md).
