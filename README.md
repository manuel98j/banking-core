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
| `mvn spring-boot:test-run` | starts the application on port 8080 with PostgreSQL in a container and two demo accounts |

To run against an existing PostgreSQL instead, set `SPRING_DATASOURCE_URL`,
`SPRING_DATASOURCE_USERNAME` and `SPRING_DATASOURCE_PASSWORD` and use
`mvn spring-boot:run`. Flyway creates the schema at startup.

Example request with the demo accounts of `mvn spring-boot:test-run`:

```bash
curl -s -X POST localhost:8080/api/transfers -H 'Content-Type: application/json' \
  -d '{"debtorIban":"IT60X0542811101000000123456","creditorIban":"DE89370400440532013000","amount":"250.00","remittanceInfo":"Test"}'
```

## Structure

Hexagonal architecture: the domain does not depend on Spring, so unit tests are
fast and mutation testing focuses on the rules.

| Package | Contents |
|---|---|
| `domain.model` | `Iban`, `Money`, `Account`, `Transfer`, `TransferStatus` |
| `domain.rules` | `LimitPolicy`, `FeeCalculator`, `BusinessCalendar`, `InterestCalculator` |
| `domain.exception` | domain rule violations |
| `application` | inbound and outbound ports, `SubmitTransferService` |
| `adapter.in.web` | REST API, errors as RFC 9457 problem details |
| `adapter.out.persistence` | JPA entities, Spring Data repositories and the adapters that implement the outbound ports on PostgreSQL |
| `config` | the only place where the domain meets Spring, including the transaction around each submission |

The database schema is versioned with Flyway in `src/main/resources/db/migration`;
Hibernate only validates it. The unit tests use in-memory repositories, which live
in the test sources.

## Consistency of balances

Every account carries a version, and the JPA adapter stores it with optimistic
locking: if two submissions debit the same account at the same time, only the
first one is stored and the other fails, so no debit is ever lost. The API answers
`409 Conflict` and the request can be retried. Since every transfer debits its
account, the same version also protects the daily limit check. The debit and the
new transfer are stored in one transaction.

## Domain rules and sources

| Rule | Source |
|---|---|
| IBAN validation: structure, length by country, mod-97 check digits | ISO 13616, ISO 7064 |
| Remittance information of at most 140 characters | SEPA Credit Transfer scheme (European Payments Council) |
| List of SEPA countries | European Payments Council |
| Closing days: Saturday, Sunday, 1/1, Good Friday, Easter Monday, 1/5, 25 and 26/12 | TARGET closing days of T2, European Central Bank |
| Rounding to two decimals with `HALF_EVEN` | banker's rounding |
| Withholding tax on interest (parameter, 26% in Italy) | Italian tax law |
| Amount limits, fees, cut-off time, interest rate | parameters defined for the thesis |

## Measurements

Record the results of every measurement in [`docs/measurements.md`](docs/measurements.md).
The pipeline in `.github/workflows/ci.yml` runs unit and integration tests with
coverage on every push, then mutation testing, and fails if either of the
thresholds defined in `pom.xml` is not met.

## Next steps

- Execution of transfers on their execution date and credit to the creditor.
- Building the baseline test suite for the experiment in chapter 5.
