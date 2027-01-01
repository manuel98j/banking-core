# Replication on an open-source project

Chapter 5 repeats the analysis of the experiment on a project written by others, to
see whether its findings hold outside the case study.

## Project

[Joda-Money](https://github.com/JodaOrg/joda-money) v2.0.3 (tag of 14 December
2025, commit `2e8a1fd`), Apache License 2.0: a small Java library for monetary
amounts, close to the domain of the case study. Main code 7,027 lines in two
packages (`org.joda.money` and `org.joda.money.format`), test code 9,240 lines,
1,495 tests (JUnit 5 and AssertJ). Only the short fragments needed to identify a
mutant are quoted below.

## How it was measured

JDK 21 and Maven, on the code of the tag. The project's own build measures
coverage with JaCoCo; PIT 1.30.2 with the default operators was added to a local
copy of its `pom.xml` only, as a profile:

```xml
<profile>
  <id>thesis-pit</id>
  <build>
    <plugins>
      <plugin>
        <groupId>org.pitest</groupId>
        <artifactId>pitest-maven</artifactId>
        <version>1.30.2</version>
        <dependencies>
          <dependency>
            <groupId>org.pitest</groupId>
            <artifactId>pitest-junit5-plugin</artifactId>
            <version>1.2.3</version>
          </dependency>
        </dependencies>
        <configuration>
          <targetClasses><param>org.joda.money.*</param></targetClasses>
          <targetTests><param>org.joda.money.*</param></targetTests>
          <outputFormats><param>XML</param><param>HTML</param></outputFormats>
          <timestampedReports>false</timestampedReports>
          <threads>4</threads>
        </configuration>
      </plugin>
    </plugins>
  </build>
</profile>
```

```bash
mvn test org.jacoco:jacoco-maven-plugin:0.8.12:report
mvn -Pthesis-pit test-compile org.pitest:pitest-maven:1.30.2:mutationCoverage
```

## Measurement (2026-12-05)

| Package | Line coverage | Branch coverage | Mutants | Killed | Survived | No coverage | Mutation score |
|---|---|---|---|---|---|---|---|
| `org.joda.money` | 95.5% | 97.7% | 522 | 447 | 72 | 3 | 85.6% |
| `org.joda.money.format` | 98.7% | 94.3% | 419 | 323 | 92 | 4 | 77.1% |
| **Total** | **96.9%** | **96.0%** | **941** | **770** | **164** | **7** | **81.8%** |

The mutation analysis took 24 seconds, the whole PIT run 28.

Compared with the case study: the starting suite covers every line and branch of
the domain and kills 80.6% of its mutants; Joda-Money's suite covers about 97% and
kills 81.8%. In both, high coverage leaves many mutants alive: 19.4% in the case
study and 17.4% in Joda-Money, besides the 7 mutants its tests do not reach.

## Classification of a sample of the survivors

The 164 survivors are too many to classify one by one, so a random sample of 40
was drawn: survivors sorted by class, line, operator and position, then
`random.Random(20261205).sample` over their indices. Each was classified with the
causes of step 3 ([experiment-survivors.md](experiment-survivors.md)); the
equivalent mutants are also split by kind.

The classification was verified as in step 3. In a copy of the project, a
candidate test was written for each sampled survivor judged killable (18 tests):
PIT killed 16 of them. Of the other two, one is killed by its test in a new JVM,
while under PIT a static cache filled by earlier mutants hides it; for the other
no killing test was found, so it is classified as equivalent. The three false
survivors were applied by hand and the original suite run in a new JVM: 3, 3 and
57 tests fail.

| Cause | Sample | Share | Estimate on the 164 survivors (95% interval) |
|---|---|---|---|
| Equivalent | 20 | 50.0% | 82 (60–104) |
| Boundary value not tested | 8 | 20.0% | |
| Case not tried | 8 | 20.0% | |
| False survivor | 3 | 7.5% | 12 (1–24) |
| Outcome not checked | 1 | 2.5% | |
| Input breaking more than one rule | 0 | 0% | |
| **Total** | **40** | **100%** | |

Equivalent mutants by kind: 11 where the same exception is thrown anyway and only
its message or origin changes (in 9 a null check is removed before code that
dereferences the same value, in 2 a parse error is reported with another message),
5 in `hashCode`, 3 where no input changes the behaviour, 1 where the documentation
leaves the choice open.

The intervals use the normal approximation with the correction for a finite
population (40 survivors sampled out of 164).

Leaving out the estimated 82 equivalent mutants, the mutation score of Joda-Money
rises from 81.8% to 89.6% (87.4–92.0%); counting the estimated false survivors as
killed too, to about 91%.

## Findings

- **High coverage, many survivors.** As in the case study, about 97% of lines and
  branches covered still leaves 164 mutants alive.
- **Equivalent mutants weigh much more here: half of the sample against 3 of 50
  in the case study.** Nearly half of them, 9 of 20, come from a style choice: the
  library checks its arguments with `void` helpers (`checkNotNull` in `MoneyUtils`
  and in `MoneyFormatter`), and PIT removes each call; when the code that follows
  dereferences the same value, the same `NullPointerException` is thrown anyway. The
  case study uses `Objects.requireNonNull`, which returns a value: PIT's default
  operators only remove calls to methods that return nothing. The raw mutation
  score underestimates Joda-Money's suite more than the case study's.
- **False survivors appear again**, this time from static state in the production
  code: currency data loaded in the static initialisation and a static cache of
  localized styles. PIT runs many mutants in the same JVM, so code that runs only
  once, or that a cache filled earlier skips, is not exercised by the later
  mutants.
- **Killable survivors** are boundary values and cases not tried, as in the case
  study: characters at the edge of the digit range, a grouping size of zero, a
  null argument on a shortcut path. No input breaking more than one rule was found
  in the sample.

## The sampled survivors

| # | Class | Line | Operator | Mutation | Cause | Killed by |
|---|---|---|---|---|---|---|
| 1 | `BigMoney` | 87 | Negate | `value.getClass() != BigInteger.class` negated: the unscaled value of a `BigDecimal` subclass is not copied | Equivalent (no input changes the behaviour) | none found: on JDK 21 the result is the same, also with a `BigInteger` subclass beyond a long (verified) |
| 2 | `BigMoney` | 157 | Void call | null check on the currency removed | Equivalent (the same exception is thrown anyway, only message or origin change) | none: `BigMoney.of` throws NullPointerException anyway |
| 3 | `BigMoney` | 158 | Void call | null check on the amount removed | Equivalent (the same exception is thrown anyway, only message or origin change) | none: `setScale` throws NullPointerException anyway |
| 4 | `BigMoney` | 159 | Void call | null check on the rounding mode removed | Equivalent (the same exception is thrown anyway, only message or origin change) | none: `setScale` throws NullPointerException anyway |
| 5 | `BigMoney` | 179 | Void call | null check on the currency removed | Equivalent (the same exception is thrown anyway, only message or origin change) | none: `BigMoney.of`, with the same message, throws NullPointerException anyway |
| 6 | `BigMoney` | 288 | Void call | null check on a value that is never null removed | Equivalent (no input changes the behaviour) | none: `of` never returns null |
| 7 | `BigMoney` | 1088 | Void call | null check on the amount removed | Equivalent (the same exception is thrown anyway, only message or origin change) | none: `compareTo` throws NullPointerException anyway |
| 8 | `BigMoney` | 1326 | Void call | null check on the rounding mode removed | Case not tried | multiplier 1 with a null rounding mode must throw (verified) |
| 9 | `BigMoney` | 1378 | Void call | null check on the divisor removed | Equivalent (the same exception is thrown anyway, only message or origin change) | none: `compareTo` throws NullPointerException anyway |
| 10 | `BigMoney` | 1490 | Void call | null check on the rounding mode removed | Case not tried | null rounding mode when no rounding is needed must throw (verified) |
| 11 | `CurrencyUnit` | 599 | Void call | null check on the locale removed | Case not tried | null locale for the currency XXX must throw (verified) |
| 12 | `DefaultCurrencyUnitDataProvider` | 79 | Negate | loop over the files of extension data negated | False survivor | detected by a normal run, 3 tests fail: the data are loaded once, in the static initialisation |
| 13 | `DefaultCurrencyUnitDataProvider` | 84 | Negate | loop reading the lines of the data files negated | False survivor | detected by a normal run, 3 tests fail (static initialisation) |
| 14 | `Money` | 95 | Void call | null check on the rounding mode removed | Equivalent (the same exception is thrown anyway, only message or origin change) | none: `setScale` throws NullPointerException anyway |
| 15 | `Money` | 1332 | Math | `+ 3` becomes `- 3` in `hashCode` | Equivalent (hash code still consistent with equals) | only by requiring specific hash codes |
| 16 | `MoneyUtils` | 232 | Boundary | `< 0` becomes `<= 0` in `min`: with equal amounts the first value is returned instead of the second | Equivalent (a choice the documentation leaves open) | none: the documentation does not say which of two equal values is returned |
| 17 | `AmountPrinterParser` | 64 | Boundary | `ch >= '0'` becomes `ch > '0'`: the digit 0 is not converted to another zero character | Boundary value not tested | amount containing 0 printed with Arabic-Indic digits (verified) |
| 18 | `AmountPrinterParser` | 96 | Boundary | `decPoint >= 0` becomes `decPoint > 0` | Equivalent (no input changes the behaviour) | none: the decimal point is never the first character of the amount |
| 19 | `AmountPrinterParser` | 143 | Boundary | `ch < zero + 10` becomes `<=`: the character after 9 counts as a digit at the start of the amount | Boundary value not tested | text starting with ':' used as decimal point (verified) |
| 20 | `AmountPrinterParser` | 156 | Boundary | the same inside the amount | Boundary value not tested | '5:' parsed as 5 followed by other text (verified) |
| 21 | `MoneyAmountStyle` | 226 | Void call | null check on the locale removed in `localize` | Case not tried | `localize(null)` on a fully specified style must throw (verified) |
| 22 | `MoneyAmountStyle` | 250 | Negate | `protoStyle == null` negated in `localize` | Case not tried | style where only the grouping size comes from the locale (verified) |
| 23 | `MoneyAmountStyle` | 274 | Negate | `protoStyle == null` negated in the cache of localized styles: the cache is never filled | False survivor | detected by a normal run, 57 tests fail: the cache is static and already full when PIT inserts the mutant |
| 24 | `MoneyAmountStyle` | 278 | Boundary | `size <= 0` becomes `size < 0`: a grouping size of 0 from the locale is kept | Boundary value not tested | locale with grouping size 0 (en_US_POSIX): verified in a new JVM, under PIT the static cache hides it |
| 25 | `MoneyAmountStyle` | 306 | Boundary | `< 0` becomes `<= 0`: the zero character U+0000 reads as unspecified | Boundary value not tested | zero character U+0000 kept (verified) |
| 26 | `MoneyAmountStyle` | 375 | Boundary | the same for the negative sign | Boundary value not tested | negative sign U+0000 kept (verified) |
| 27 | `MoneyAmountStyle` | 478 | Boundary | `sizeVal <= 0` becomes `< 0`: a grouping size of 0 is accepted | Boundary value not tested | grouping size 0 refused (verified) |
| 28 | `MoneyAmountStyle` | 516 | Negate | `extendedGroupingSize != null` negated: a negative extended grouping size is accepted | Case not tried | negative extended grouping size refused (verified) |
| 29 | `MoneyAmountStyle` | 654 | Math | `* 17` becomes `/ 17` in `hashCode` | Equivalent (hash code still consistent with equals) | only by requiring specific hash codes |
| 30 | `MoneyAmountStyle` | 659 | Math | `* 17` becomes `/ 17` in `hashCode` | Equivalent (hash code still consistent with equals) | only by requiring specific hash codes |
| 31 | `MoneyAmountStyle` | 662 | Negate | `absValue ? 3 : 9` negated in `hashCode` | Equivalent (hash code still consistent with equals) | only by requiring specific hash codes |
| 32 | `MoneyAmountStyle` | 663 | Zero return | `hashCode` returns 0 | Equivalent (hash code still consistent with equals) | only by requiring different hash codes for different styles |
| 33 | `MoneyFormatter` | 75 | Void call | null check on the parsers removed in a non-public constructor | Equivalent (the same exception is thrown anyway, only message or origin change) | none: `parsers.length` throws NullPointerException anyway |
| 34 | `MoneyFormatter` | 126 | Void call | null check on the locale removed in `withLocale` | Equivalent (the same exception is thrown anyway, only message or origin change) | none: the constructor, with the same message, throws NullPointerException anyway |
| 35 | `MoneyFormatter` | 234 | Negate | `result.isError()` negated: a parse error is reported with another message | Equivalent (the same exception is thrown anyway, only message or origin change) | none: the same `MoneyFormatException` is thrown, only the message changes |
| 36 | `MoneyFormatter` | 236 | Negate | `!result.isFullyParsed()` negated: another message | Equivalent (the same exception is thrown anyway, only message or origin change) | none: the same `MoneyFormatException` is thrown, only the message changes |
| 37 | `MoneyFormatterBuilder` | 130 | Null return | `appendCurrencyNumericCode` returns null instead of the builder | Outcome not checked | check the builder returned for chaining: the tests ignore it (verified) |
| 38 | `MoneyFormatterBuilder` | 341 | Boundary | `endPos > length` becomes `>=`: a numeric code at the very end of the text is an error | Boundary value not tested | parse '826' (verified) |
| 39 | `MoneyParseContext` | 125 | Void call | null check on the text removed in `setText` | Case not tried | `setText(null)` must throw (verified) |
| 40 | `MoneyParseContext` | 277 | Void call | the locale of the chosen sub-parse is no longer copied back | Case not tried | custom parser in `appendSigned` that changes the locale (verified) |
