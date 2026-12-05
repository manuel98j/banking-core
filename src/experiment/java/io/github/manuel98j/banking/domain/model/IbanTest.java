package io.github.manuel98j.banking.domain.model;

import io.github.manuel98j.banking.domain.exception.InvalidIbanException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Rule R1: structure, length for the country, mod-97 check digits. */
class IbanTest {

    private static final String ITALIAN_IBAN = "IT60X0542811101000000123456";

    @Test
    void acceptsAValidIban() {
        assertThat(Iban.of(ITALIAN_IBAN).value()).isEqualTo(ITALIAN_IBAN);
    }

    @Test
    void rejectsAnIbanWithAWrongStructure() {
        assertThatThrownBy(() -> Iban.of("IT60X054")).isInstanceOf(InvalidIbanException.class);
    }

    @Test
    void rejectsAnIbanWithTheWrongLengthForItsCountry() {
        // Italian IBANs have 27 characters, this one 26
        assertThatThrownBy(() -> Iban.of("IT60X054281110100000012345")).isInstanceOf(InvalidIbanException.class);
    }

    @Test
    void rejectsAnIbanWithWrongCheckDigits() {
        assertThatThrownBy(() -> Iban.of("IT61X0542811101000000123456")).isInstanceOf(InvalidIbanException.class);
    }

    // Added to complete line and branch coverage (step 2 of the method)

    @Test
    void isValidTellsAValidIbanFromAnInvalidOne() {
        assertThat(Iban.isValid(ITALIAN_IBAN)).isTrue();
        assertThat(Iban.isValid("IT60X054")).isFalse();
    }

    @Test
    void rejectsAMissingIban() {
        assertThatThrownBy(() -> Iban.of(null)).isInstanceOf(InvalidIbanException.class);
    }

    @Test
    void rejectsAnIbanLongerThan34Characters() {
        assertThatThrownBy(() -> Iban.of(ITALIAN_IBAN + "1234567890123")).isInstanceOf(InvalidIbanException.class);
    }

    @Test
    void rejectsACountryCodeThatIsNotTwoLetters() {
        assertThatThrownBy(() -> Iban.of("1T60X0542811101000000123456")).isInstanceOf(InvalidIbanException.class);
        assertThatThrownBy(() -> Iban.of("I_60X0542811101000000123456")).isInstanceOf(InvalidIbanException.class);
    }

    @Test
    void rejectsCheckDigitsThatAreNotDigits() {
        assertThatThrownBy(() -> Iban.of("ITX0X0542811101000000123456")).isInstanceOf(InvalidIbanException.class);
        assertThatThrownBy(() -> Iban.of("IT6XX0542811101000000123456")).isInstanceOf(InvalidIbanException.class);
    }

    @Test
    void rejectsASymbolInTheAccountNumber() {
        assertThatThrownBy(() -> Iban.of("IT60X05428111010000001234-6")).isInstanceOf(InvalidIbanException.class);
    }

    @Test
    void exposesCheckDigitsAndAccountNumber() {
        Iban iban = Iban.of(ITALIAN_IBAN);

        assertThat(iban.checkDigits()).isEqualTo("60");
        assertThat(iban.bban()).isEqualTo("X0542811101000000123456");
    }

    @Test
    void isFormattedInGroupsOfFourCharacters() {
        assertThat(Iban.of(ITALIAN_IBAN).formatted()).isEqualTo("IT60 X054 2811 1010 0000 0123 456");
    }

    @Test
    void ibansWithTheSameValueAreEqual() {
        Iban iban = Iban.of(ITALIAN_IBAN);
        Iban sameIban = Iban.of("it60 x054 2811 1010 0000 0123 456");

        assertThat(iban).isEqualTo(sameIban).hasSameHashCodeAs(sameIban);
        assertThat(iban).isNotEqualTo(ITALIAN_IBAN);
    }

    // Added in the revision (step 4 of the method)

    @Test
    void acceptsAnIbanOfTheMinimumLength() {
        // Norway, 15 characters: example of the IBAN registry
        assertThat(Iban.isValid("NO9386011117947")).isTrue();
    }

    @Test
    void acceptsAnIbanOfTheMaximumLength() {
        // 34 characters, the maximum of ISO 13616: no country uses it, so the IBAN is
        // synthetic, with check digits computed separately
        assertThat(Iban.isValid("ZZ971234567890123456789012345678AB")).isTrue();
    }

    @Test
    void acceptsTheLettersAAndZ() {
        // Azerbaijan: example of the IBAN registry
        assertThat(Iban.isValid("AZ21NABZ00000000137010001944")).isTrue();
    }

    @Test
    void formatsAnIbanWhoseLengthIsAMultipleOfFour() {
        // Belgium, 16 characters: example of the IBAN registry
        assertThat(Iban.of("BE68539007547034").formatted()).isEqualTo("BE68 5390 0754 7034");
    }

    @Test
    void rejectsACountryCodeWithADigitEvenIfTheCheckDigitsMatch() {
        // the check digits are right, so only the structure can make it invalid
        assertThatThrownBy(() -> Iban.of("1T91X0542811101000000123456")).isInstanceOf(InvalidIbanException.class);
    }

    @Test
    void rejectsALetterAmongTheCheckDigitsEvenIfTheRemainderIsRight() {
        assertThatThrownBy(() -> Iban.of("ITX0X0542811101000000123402")).isInstanceOf(InvalidIbanException.class);
    }

    @Test
    void rejectsTheWrongLengthForTheCountryEvenIfTheCheckDigitsMatch() {
        // Italian IBANs have 27 characters: this one has 26, with valid check digits
        assertThatThrownBy(() -> Iban.of("IT90X054281110100000012345")).isInstanceOf(InvalidIbanException.class);
    }
}
