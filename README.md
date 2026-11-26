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

JDK 21 and Maven 3.9. If your default JDK is a different version:

```bash
export JAVA_HOME=$(/usr/libexec/java_home -v 21)
```

| Command | What it does |
|---|---|
| `mvn verify` | tests, JaCoCo report in `target/site/jacoco`, line coverage threshold |
| `mvn -Pmutation verify` | same as above, plus mutation testing with PIT: report in `target/pit-reports`, mutation score threshold |
| `mvn spring-boot:run` | starts the application on port 8080 |

Example request with the demo accounts loaded at startup:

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
| `adapter.out.memory` | temporary in-memory repositories |
| `config` | the only place where the domain meets Spring |

## Domain rules and sources

| Rule | Source |
|---|---|
| IBAN validation: structure, length by country, mod-97 check digits | ISO 13616, ISO 7064 |
| Remittance information of at most 140 characters | SEPA Credit Transfer scheme (European Payments Council) |
| List of SEPA countries | European Payments Council |
| Closing days: 1/1, Good Friday, Easter Monday, 1/5, 25 and 26/12 | TARGET2 calendar, European Central Bank |
| Rounding to two decimals with `HALF_EVEN` | banker's rounding |
| Withholding tax on interest (parameter, 26% in Italy) | Italian tax law |
| Amount limits, fees, cut-off time, interest rate | parameters defined for the thesis |

## Measurements

Record the results of every measurement in [`docs/measurements.md`](docs/measurements.md).
The pipeline in `.github/workflows/ci.yml` runs tests and coverage on every push,
then mutation testing, and fails if either of the thresholds defined in `pom.xml`
is not met.

## Next steps

- Persistence: JPA adapter on PostgreSQL, schema migrations, optimistic locking
  for balance consistency, integration tests with Testcontainers (tag
  `integration`, excluded from the fast build).
- Execution of transfers on their execution date and credit to the creditor.
- Building the baseline test suite for the experiment in chapter 5.
