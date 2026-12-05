package io.github.manuel98j.banking.domain.rules;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/** Rules R8 (cut-off time at 16:00) and R9 (business days). */
class BusinessCalendarTest {

    private static final LocalTime CUT_OFF = LocalTime.of(16, 0);

    private final BusinessCalendar calendar = new BusinessCalendar(CUT_OFF, Set.of());

    // R9

    @Test
    void anOrdinaryWeekdayIsABusinessDay() {
        assertThat(calendar.isBusinessDay(LocalDate.of(2027, 3, 2))).isTrue();
    }

    @Test
    void saturdayIsNotABusinessDay() {
        assertThat(calendar.isBusinessDay(LocalDate.of(2027, 3, 6))).isFalse();
    }

    @Test
    void sundayIsNotABusinessDay() {
        assertThat(calendar.isBusinessDay(LocalDate.of(2027, 3, 7))).isFalse();
    }

    @Test
    void christmasIsNotABusinessDay() {
        // 25 December 2026 is a Friday
        assertThat(calendar.isBusinessDay(LocalDate.of(2026, 12, 25))).isFalse();
    }

    @Test
    void goodFridayIsNotABusinessDay() {
        // Easter 2027 falls on 28 March
        assertThat(calendar.isBusinessDay(LocalDate.of(2027, 3, 26))).isFalse();
    }

    @Test
    void aConfiguredClosingDayIsNotABusinessDay() {
        LocalDate closingDay = LocalDate.of(2027, 6, 2);
        BusinessCalendar withClosingDay = new BusinessCalendar(CUT_OFF, Set.of(closingDay));

        assertThat(withClosingDay.isBusinessDay(closingDay)).isFalse();
    }

    // R8

    @Test
    void aTransferSubmittedBeforeTheCutOffIsExecutedTheSameDay() {
        assertThat(calendar.executionDate(LocalDateTime.of(2027, 3, 2, 10, 0)))
                .isEqualTo(LocalDate.of(2027, 3, 2));
    }

    @Test
    void aTransferSubmittedAfterTheCutOffIsExecutedTheNextBusinessDay() {
        assertThat(calendar.executionDate(LocalDateTime.of(2027, 3, 2, 18, 0)))
                .isEqualTo(LocalDate.of(2027, 3, 3));
    }

    @Test
    void aTransferSubmittedOnANonBusinessDayIsExecutedTheNextBusinessDay() {
        assertThat(calendar.executionDate(LocalDateTime.of(2027, 3, 6, 10, 0)))
                .isEqualTo(LocalDate.of(2027, 3, 8));
    }

    // Added to complete line and branch coverage (step 2 of the method)

    @Test
    void exposesTheCutOffTime() {
        assertThat(calendar.cutOffTime()).isEqualTo(CUT_OFF);
    }

    // Added in the revision (step 4 of the method)

    @Test
    void easterSundayIsRightInYearsOfDifferentCenturies() {
        // dates computed with Gauss's algorithm, independent of the one in the code
        assertThat(BusinessCalendar.easterSunday(1981)).isEqualTo(LocalDate.of(1981, 4, 19));
        assertThat(BusinessCalendar.easterSunday(2021)).isEqualTo(LocalDate.of(2021, 4, 4));
        assertThat(BusinessCalendar.easterSunday(2033)).isEqualTo(LocalDate.of(2033, 4, 17));
    }
}
