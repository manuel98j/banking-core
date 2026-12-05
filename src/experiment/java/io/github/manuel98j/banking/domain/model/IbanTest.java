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
}
