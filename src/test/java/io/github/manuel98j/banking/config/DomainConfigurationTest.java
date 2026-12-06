package io.github.manuel98j.banking.config;

import io.github.manuel98j.banking.domain.rules.BusinessCalendar;
import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DomainConfigurationTest {

    private static final LocalDate REPUBLIC_DAY = LocalDate.of(2027, 6, 2);     // Wednesday
    private static final LocalDate ALL_SAINTS_DAY = LocalDate.of(2027, 11, 1);  // Monday

    private final DomainConfiguration configuration = new DomainConfiguration();

    @Test
    void withoutAdditionalClosingDaysOnlyTheTargetOnesApply() {
        BusinessCalendar calendar = configuration.businessCalendar("16:00", new MockEnvironment());

        assertThat(calendar.isBusinessDay(REPUBLIC_DAY)).isTrue();
    }

    @Test
    void anEmptyListAddsNoClosingDay() {
        // the default in application.yml, "additional-closing-days: []", reaches Spring as an empty value
        MockEnvironment environment = new MockEnvironment()
                .withProperty("banking.additional-closing-days", "");

        assertThat(configuration.businessCalendar("16:00", environment).isBusinessDay(REPUBLIC_DAY)).isTrue();
    }

    @Test
    void readsAdditionalClosingDaysFromAYamlList() {
        MockEnvironment environment = new MockEnvironment()
                .withProperty("banking.additional-closing-days[0]", "2027-06-02")
                .withProperty("banking.additional-closing-days[1]", "2027-11-01");

        BusinessCalendar calendar = configuration.businessCalendar("16:00", environment);

        assertThat(calendar.isBusinessDay(REPUBLIC_DAY)).isFalse();
        assertThat(calendar.isBusinessDay(ALL_SAINTS_DAY)).isFalse();
        assertThat(calendar.isBusinessDay(REPUBLIC_DAY.plusDays(1))).isTrue();
    }

    @Test
    void readsAdditionalClosingDaysFromACommaSeparatedValueIgnoringEmptyItems() {
        MockEnvironment environment = new MockEnvironment()
                .withProperty("banking.additional-closing-days", "2027-06-02, 2027-11-01,");

        BusinessCalendar calendar = configuration.businessCalendar("16:00", environment);

        assertThat(calendar.isBusinessDay(REPUBLIC_DAY)).isFalse();
        assertThat(calendar.isBusinessDay(ALL_SAINTS_DAY)).isFalse();
    }

    @Test
    void theExecutionDateSkipsAnAdditionalClosingDay() {
        MockEnvironment environment = new MockEnvironment()
                .withProperty("banking.additional-closing-days", "2027-06-02");

        BusinessCalendar calendar = configuration.businessCalendar("16:00", environment);

        // Tuesday after the cut-off time: the next business day is Thursday
        assertThat(calendar.executionDate(LocalDateTime.of(2027, 6, 1, 17, 0)))
                .isEqualTo(LocalDate.of(2027, 6, 3));
    }

    @Test
    void anInvalidDateStopsTheStartup() {
        MockEnvironment environment = new MockEnvironment()
                .withProperty("banking.additional-closing-days", "2027-02-30");

        assertThatThrownBy(() -> configuration.businessCalendar("16:00", environment))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("banking.additional-closing-days")
                .hasMessageContaining("2027-02-30");
    }
}
