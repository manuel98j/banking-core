# Survivors of the starting suite

Step 3 of the experiment ([experiment.md](experiment.md)): the 50 mutants that
survived the starting suite (commit `8a6bb84`, production code of `5f23a1f`), each
with the rule of chapter 2 it belongs to and the cause of its survival.

Causes, defined so that the choice is mechanical:

- **Boundary value not tested**: only a value at the edge of a class of inputs
  kills the mutant.
- **Input breaking more than one rule**: the invalid inputs of the tests also
  break a rule checked later, which throws the same exception, so disabling the
  first check changes nothing.
- **Outcome not checked**: an existing test already makes the mutant behave
  differently, but does not check the output that changes.
- **Case not tried**: only an input, a path or a method that no test uses kills
  the mutant, and it is not a boundary value.
- **Equivalent**: no test can kill the mutant, or only one requiring more than
  the contract of the method.
- **False survivor**: a normal run of the suite detects the defect, PIT does not.
  The inputs that reveal it are built in static fields of the test classes, which
  are initialised once per JVM, while PIT runs many mutants in the same JVM.

Rules as in chapter 2 of the thesis (R1–R11, RF7 and RF8); "—" marks code that no
rule covers: presentation, hash codes, accessors.

The last column is verified. In a copy of the project, a test like the one
described killed the mutant under PIT; the two false survivors were also applied
by hand, and the starting suite failed in a new JVM.

| # | Class | Line | Operator | Mutation | Rule | Cause | Killed by (verified) |
|---|---|---|---|---|---|---|---|
| 1 | `Iban` | 70 | Boundary | `length < 15` becomes `<= 15`: a 15-character IBAN is refused | R1 | Boundary value not tested | valid 15-character IBAN (Norway) accepted |
| 2 | `Iban` | 70 | Boundary | `length > 34` becomes `>= 34`: a 34-character IBAN is refused | R1 | Boundary value not tested | valid 34-character IBAN accepted (synthetic: no country uses 34 characters) |
| 3 | `Iban` | 74 | True return | the check that the country code is two letters always passes | R1 | Input breaking more than one rule | country code with a digit but valid check digits refused |
| 4 | `Iban` | 77 | True return | the check that the check digits are digits always passes | R1 | Input breaking more than one rule | letter among the check digits, with a valid mod 97, refused |
| 5 | `Iban` | 86 | Negate | `expected == null` becomes `!= null`: the length for the country is no longer checked, unlisted countries fail with NullPointerException | R1 | False survivor | detected by a normal run (Brazilian IBAN in a static field of `FeeCalculatorTest`, 5 tests fail); also: Italian IBAN of 26 characters with valid check digits refused |
| 6 | `Iban` | 86 | True return | the check of the length for the country always passes | R1 | Input breaking more than one rule | Italian IBAN of 26 characters with valid check digits refused |
| 7 | `Iban` | 91 | Math | `length * 2` becomes `length / 2`: initial capacity of a `StringBuilder` | R1 | Equivalent | none: only the memory allocation changes |
| 8 | `Iban` | 104 | Boundary | `c >= 'A'` becomes `c > 'A'`: A is not a letter | R1 | Boundary value not tested | valid IBAN containing A (Azerbaijan) accepted |
| 9 | `Iban` | 104 | Boundary | `c <= 'Z'` becomes `c < 'Z'`: Z is not a letter | R1 | Boundary value not tested | valid IBAN containing Z (Azerbaijan) accepted |
| 10 | `Iban` | 108 | Boundary | `c <= '9'` becomes `c < '9'`: 9 is not a digit | R1 | False survivor | detected by a normal run: 28 tests fail on the German and Brazilian IBANs of static fields |
| 11 | `Iban` | 130 | Boundary | `i < length` becomes `i <= length` in `formatted`: trailing space when the length is a multiple of 4 | — | Boundary value not tested | Belgian IBAN (16 characters) formatted without a trailing space |
| 12 | `Iban` | 152 | Zero return | `hashCode` returns 0 | — | Equivalent | only by requiring different hash codes for different IBANs, which the `hashCode` contract does not |
| 13 | `Iban` | 157 | Empty return | `toString` returns an empty string | — | Outcome not checked | check `toString`: it ends up in the error messages of the API, never checked |
| 14 | `BusinessCalendar` | 79 | Math | `b = year / 100` becomes `year * 100` | R9 | Case not tried | Easter of another year (1981, 2021, 2033) |
| 15 | `BusinessCalendar` | 83 | Math | `(b + 8) / 25` becomes `(b - 8) / 25` | R9 | Case not tried | Easter of another year (2021) |
| 16 | `BusinessCalendar` | 84 | Math | `(b - f + 1) / 3` becomes `(b + f + 1) / 3` | R9 | Case not tried | Easter of another year (2021) |
| 17 | `BusinessCalendar` | 84 | Math | `(b - f + 1) / 3` becomes `(b - f - 1) / 3` | R9 | Case not tried | Easter of a year of another century (1981): the result never changes between 2000 and 2099 |
| 18 | `BusinessCalendar` | 85 | Math | `+ 15` becomes `- 15` in the computation of h | R9 | Case not tried | Easter of another year (2033) |
| 19 | `BusinessCalendar` | 88 | Math | `32 + 2 * e` becomes `32 - 2 * e` | R9 | Case not tried | Easter of a year of another century (1981): the result never changes between 2000 and 2099 |
| 20 | `BusinessCalendar` | 88 | Math | `+ 2 * i` becomes `- 2 * i`: in 2027 Easter moves to 25 March, so Easter Monday falls on the 26th, the day the test checks | R9 | Case not tried | another closing day of 2027 (Easter Monday, 29 March) or Easter of another year (1981, 2021, 2033) |
| 21 | `BusinessCalendar` | 89 | Math | `11 * h` becomes `11 / h` | R9 | Case not tried | Easter of a year needing the correction m = 1 (1981) |
| 22 | `BusinessCalendar` | 89 | Math | `22 * l` becomes `22 / l` | R9 | Case not tried | Easter of another year (1981) |
| 23 | `BusinessCalendar` | 89 | Math | `a + 11 * h` becomes `a - 11 * h` | R9 | Case not tried | Easter of a year needing the correction m = 1 (1981) |
| 24 | `BusinessCalendar` | 89 | Math | `+ 22 * l` becomes `- 22 * l` | R9 | Case not tried | Easter of a year needing the correction m = 1 (1981) |
| 25 | `BusinessCalendar` | 90 | Math | `h + l` becomes `h - l` in the month | R9 | Case not tried | Easter of another year (2021) |
| 26 | `BusinessCalendar` | 90 | Math | `- 7 * m` becomes `+ 7 * m` in the month | R9 | Case not tried | Easter of a year needing the correction m = 1 (1981) |
| 27 | `BusinessCalendar` | 91 | Math | `- 7 * m` becomes `+ 7 * m` in the day | R9 | Case not tried | Easter of a year needing the correction m = 1 (1981) |
| 28 | `Money` | 58 | Void call | `minus` no longer checks the currency | R2 | Case not tried | subtraction between euro and dollars refused (the check is tested on `plus` only) |
| 29 | `Money` | 67 | Void call | `isGreaterThan` no longer checks the currency | R2 | Case not tried | comparison between euro and dollars refused |
| 30 | `Money` | 68 | Boundary | `> 0` becomes `>= 0` in `isGreaterThan`: equal amounts count as greater (also R4 and R7) | R6 | Boundary value not tested | amount equal to the per-transaction limit of 15,000 € allowed |
| 31 | `Money` | 72 | Void call | `isLessThan` no longer checks the currency | R2 | Case not tried | comparison between euro and dollars refused |
| 32 | `Money` | 73 | Boundary | `< 0` becomes `<= 0` in `isLessThan`: equal amounts count as less | R7 | Boundary value not tested | `isLessThan` between equal amounts is false; only a direct test of `Money` kills it, because in the fee calculation the result does not change |
| 33 | `Money` | 77 | Boundary | `< 0` becomes `<= 0` in `isNegative`: zero counts as negative (also R4: an account cannot be opened with a zero balance) | R3 | Boundary value not tested | transfer with a zero fee accepted |
| 34 | `Money` | 81 | Boundary | `> 0` becomes `>= 0` in `isPositive`: zero counts as positive | R3 | Boundary value not tested | transfer of 0.00 € refused |
| 35 | `Money` | 104 | Void call | `compareTo` no longer checks the currency (not used by the application) | R2 | Case not tried | comparison between euro and dollars refused |
| 36 | `Money` | 121 | Zero return | `hashCode` returns 0 | — | Equivalent | only by requiring different hash codes for different amounts, which the `hashCode` contract does not |
| 37 | `Money` | 126 | Empty return | `toString` returns an empty string | — | Outcome not checked | check `toString`: it ends up in the error messages of the API, never checked |
| 38 | `Transfer` | 63 | Boundary | `> 140` becomes `>= 140`: remittance information of 140 characters refused | R3 | Boundary value not tested | remittance information of exactly 140 characters accepted |
| 39 | `Transfer` | 160 | Null return | `executionDate()` returns null | — | Outcome not checked | check the execution date of a transfer: persistence and API use it, the tests only put it in an exception message |
| 40 | `TransferSettlement` | 58 | Void call | `executeTowardsAccount` no longer checks the debtor's account | RF7 | Case not tried | execution with another account as debtor refused (the check is tested on cancellation only) |
| 41 | `TransferSettlement` | 59 | Void call | `executeTowardsAccount` no longer checks the creditor's account | RF7 | Case not tried | execution with another account as creditor refused |
| 42 | `TransferSettlement` | 60 | Void call | `executeTowardsAccount` no longer checks the execution date | RF7 | Case not tried | internal transfer executed before its date refused (the date is tested on the path towards another bank only) |
| 43 | `TransferSettlement` | 64 | Null return | returns null instead of the creditor's account, which the application stores | RF7 | Outcome not checked | check the account returned by the execution |
| 44 | `TransferSettlement` | 68 | Null return | returns null instead of the refunded debtor's account | RF8 | Outcome not checked | check the account returned by the rejection |
| 45 | `Account` | 59 | Void call | `credit` no longer refuses non-positive amounts: a negative credit lowers the balance without the funds check | R4 | Case not tried | credit of -250 € refused (the check is tested on `debit` only) |
| 46 | `InterestCalculator` | 26 | Boundary | `rate < 0` becomes `<= 0`: a zero rate is refused | R10 | Boundary value not tested | zero rate accepted |
| 47 | `InterestCalculator` | 29 | Boundary | `tax < 0` becomes `<= 0`: a zero withholding tax is refused | R10 | Boundary value not tested | zero withholding tax accepted |
| 48 | `InterestCalculator` | 29 | Boundary | `tax > 1` becomes `>= 1`: a withholding tax of 100% is refused | R10 | Boundary value not tested | withholding tax of 1 accepted |
| 49 | `InterestCalculator` | 36 | Boundary | `days < 0` becomes `<= 0`: a period of zero days is refused | R10 | Boundary value not tested | zero days give zero interest |
| 50 | `TransferStatus` | 39 | True return | `isFinal` always returns true (not used by the application) | R11 | Case not tried | CREATED is not a final state (only a final state is tested) |
