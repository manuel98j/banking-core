package io.github.manuel98j.banking.domain.model;

import io.github.manuel98j.banking.domain.exception.InvalidIbanException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class IbanTest {

    @ParameterizedTest
    @ValueSource(strings = {
            "IT60X0542811101000000123456",
            "DE89370400440532013000",
            "NL91ABNA0417164300",
            "FR1420041010050500013M02606",
            "GB82WEST12345698765432"
    })
    void acceptsPublishedSampleIbans(String value) {
        assertThat(Iban.isValid(value)).isTrue();
    }

    @Test
    void normalizesSpacesAndLowerCase() {
        Iban iban = Iban.of("it60 x054 2811 1010 0000 0123 456");

        assertThat(iban.value()).isEqualTo("IT60X0542811101000000123456");
    }

    @Test
    void splitsIntoParts() {
        Iban iban = Iban.of("IT60X0542811101000000123456");

        assertThat(iban.countryCode()).isEqualTo("IT");
        assertThat(iban.checkDigits()).isEqualTo("60");
        assertThat(iban.bban()).isEqualTo("X0542811101000000123456");
    }

    @Test
    void formatsInGroupsOfFour() {
        assertThat(Iban.of("IT60X0542811101000000123456").formatted())
                .isEqualTo("IT60 X054 2811 1010 0000 0123 456");
    }

    @Test
    void rejectsWrongCheckDigits() {
        assertThatThrownBy(() -> Iban.of("IT61X0542811101000000123456"))
                .isInstanceOf(InvalidIbanException.class)
                .hasMessageContaining("check digits");
    }

    @Test
    void rejectsLengthDifferentFromTheCountryLength() {
        assertThatThrownBy(() -> Iban.of("IT60X054281110100000012345"))
                .isInstanceOf(InvalidIbanException.class)
                .hasMessageContaining("structure");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"IT60", "1T60X0542811101000000123456", "ITX0X0542811101000000123456",
            "IT60X05428111010000001234-6"})
    void rejectsInvalidStructures(String value) {
        assertThat(Iban.isValid(value)).isFalse();
    }

    @Test
    void equalIbansAreEquivalent() {
        assertThat(Iban.of("IT60X0542811101000000123456"))
                .isEqualTo(Iban.of("it60x0542811101000000123456"))
                .hasSameHashCodeAs(Iban.of("IT60X0542811101000000123456"));
    }
}
