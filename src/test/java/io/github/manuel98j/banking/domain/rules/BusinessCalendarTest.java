package io.github.manuel98j.banking.domain.rules;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class BusinessCalendarTest {

    private final BusinessCalendar calendar = new BusinessCalendar(LocalTime.of(16, 0), Set.of());

    @ParameterizedTest
    @CsvSource({"2024, 2024-03-31", "2025, 2025-04-20", "2026, 2026-04-05", "2027, 2027-03-28"})
    void computesEasterSunday(int year, LocalDate expected) {
        assertThat(BusinessCalendar.easterSunday(year)).isEqualTo(expected);
    }

    @Test
    void targetClosingDays() {
        assertThat(BusinessCalendar.targetClosingDays(2027)).containsExactlyInAnyOrder(
                LocalDate.of(2027, 1, 1),
                LocalDate.of(2027, 3, 26),
                LocalDate.of(2027, 3, 29),
                LocalDate.of(2027, 5, 1),
                LocalDate.of(2027, 12, 25),
                LocalDate.of(2027, 12, 26));
    }

    @Test
    void weekendsAndHolidaysAreNotBusinessDays() {
        assertThat(calendar.isBusinessDay(LocalDate.of(2027, 3, 6))).isFalse();   // Saturday
        assertThat(calendar.isBusinessDay(LocalDate.of(2027, 3, 29))).isFalse();  // Easter Monday
        assertThat(calendar.isBusinessDay(LocalDate.of(2027, 3, 3))).isTrue();    // Wednesday
    }

    @Test
    void withinCutOffExecutesTheSameDay() {
        assertThat(calendar.executionDate(LocalDateTime.of(2027, 3, 3, 15, 30)))
                .isEqualTo(LocalDate.of(2027, 3, 3));
    }

    @Test
    void afterCutOffMovesToTheNextBusinessDay() {
        assertThat(calendar.executionDate(LocalDateTime.of(2027, 3, 5, 16, 30)))   // Friday
                .isEqualTo(LocalDate.of(2027, 3, 8));                               // Monday
    }

    @Test
    void additionalHolidaysAreConfigurable() {
        LocalDate patronSaintDay = LocalDate.of(2027, 12, 7);
        BusinessCalendar milan = new BusinessCalendar(LocalTime.of(16, 0), Set.of(patronSaintDay));

        assertThat(milan.isBusinessDay(patronSaintDay)).isFalse();
    }
}
