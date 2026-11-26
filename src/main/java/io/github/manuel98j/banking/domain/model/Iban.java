package io.github.manuel98j.banking.domain.model;

import io.github.manuel98j.banking.domain.exception.InvalidIbanException;

import java.math.BigInteger;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/**
 * International Bank Account Number.
 *
 * <p>Validation follows ISO 13616: structure, expected length for the country
 * and check digits verified with the mod-97 algorithm defined by ISO 7064.
 * The length table covers the countries used in the case study; for countries
 * not listed only the general length bounds apply.
 */
public final class Iban {

    private static final Map<String, Integer> LENGTH_BY_COUNTRY = Map.of(
            "IT", 27,
            "DE", 22,
            "FR", 27,
            "ES", 24,
            "NL", 18,
            "BE", 16,
            "PT", 25,
            "IE", 22);

    private static final int MIN_LENGTH = 15;
    private static final int MAX_LENGTH = 34;
    private static final int EXPECTED_REMAINDER = 1;
    private static final BigInteger MODULUS = BigInteger.valueOf(97);

    private final String value;

    private Iban(String value) {
        this.value = value;
    }

    /** Creates an IBAN from a string, tolerating spaces and lower case. */
    public static Iban of(String raw) {
        String normalized = normalize(raw);
        if (!hasValidStructure(normalized)) {
            throw new InvalidIbanException("Invalid IBAN structure: " + raw);
        }
        if (!hasValidCheckDigits(normalized)) {
            throw new InvalidIbanException("Invalid IBAN check digits: " + raw);
        }
        return new Iban(normalized);
    }

    public static boolean isValid(String raw) {
        try {
            of(raw);
            return true;
        } catch (InvalidIbanException e) {
            return false;
        }
    }

    static String normalize(String raw) {
        if (raw == null) {
            return "";
        }
        return raw.replace(" ", "").toUpperCase(Locale.ROOT);
    }

    static boolean hasValidStructure(String candidate) {
        if (candidate.length() < MIN_LENGTH || candidate.length() > MAX_LENGTH) {
            return false;
        }
        if (!isLetter(candidate.charAt(0)) || !isLetter(candidate.charAt(1))) {
            return false;
        }
        if (!isDigit(candidate.charAt(2)) || !isDigit(candidate.charAt(3))) {
            return false;
        }
        for (int i = 4; i < candidate.length(); i++) {
            char c = candidate.charAt(i);
            if (!isLetter(c) && !isDigit(c)) {
                return false;
            }
        }
        Integer expected = LENGTH_BY_COUNTRY.get(candidate.substring(0, 2));
        return expected == null || expected == candidate.length();
    }

    static boolean hasValidCheckDigits(String candidate) {
        String rearranged = candidate.substring(4) + candidate.substring(0, 4);
        StringBuilder numeric = new StringBuilder(rearranged.length() * 2);
        for (int i = 0; i < rearranged.length(); i++) {
            char c = rearranged.charAt(i);
            if (isDigit(c)) {
                numeric.append(c);
            } else {
                numeric.append(c - 'A' + 10);
            }
        }
        return new BigInteger(numeric.toString()).mod(MODULUS).intValue() == EXPECTED_REMAINDER;
    }

    private static boolean isLetter(char c) {
        return c >= 'A' && c <= 'Z';
    }

    private static boolean isDigit(char c) {
        return c >= '0' && c <= '9';
    }

    public String countryCode() {
        return value.substring(0, 2);
    }

    public String checkDigits() {
        return value.substring(2, 4);
    }

    public String bban() {
        return value.substring(4);
    }

    public String value() {
        return value;
    }

    /** Representation in groups of four characters, as printed on paper documents. */
    public String formatted() {
        StringBuilder result = new StringBuilder();
        for (int i = 0; i < value.length(); i += 4) {
            if (i > 0) {
                result.append(' ');
            }
            result.append(value, i, Math.min(i + 4, value.length()));
        }
        return result.toString();
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof Iban iban)) {
            return false;
        }
        return value.equals(iban.value);
    }

    @Override
    public int hashCode() {
        return Objects.hash(value);
    }

    @Override
    public String toString() {
        return value;
    }
}
