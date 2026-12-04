package io.github.manuel98j.banking.domain.rules;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Business days and cut-off time used to compute the execution date of a
 * transfer.
 *
 * <p>Business days follow T2, the Eurosystem settlement system that replaced
 * TARGET2 in March 2023. T2 is closed on Saturdays, Sundays and, for euro
 * payments, on the TARGET closing days published by the European Central Bank:
 * 1 January, Good Friday, Easter Monday, 1 May, 25 and 26 December. Further
 * closing days can be added with {@code additionalHolidays}.
 */
public final class BusinessCalendar {

    private final LocalTime cutOffTime;
    private final Set<LocalDate> additionalHolidays;
    private final Map<Integer, Set<LocalDate>> targetClosingDaysByYear = new ConcurrentHashMap<>();

    public BusinessCalendar(LocalTime cutOffTime, Set<LocalDate> additionalHolidays) {
        this.cutOffTime = Objects.requireNonNull(cutOffTime, "cutOffTime");
        this.additionalHolidays = Set.copyOf(additionalHolidays);
    }

    public boolean isBusinessDay(LocalDate day) {
        DayOfWeek dayOfWeek = day.getDayOfWeek();
        if (dayOfWeek == DayOfWeek.SATURDAY || dayOfWeek == DayOfWeek.SUNDAY) {
            return false;
        }
        Set<LocalDate> closingDaysOfYear =
                targetClosingDaysByYear.computeIfAbsent(day.getYear(), BusinessCalendar::targetClosingDays);
        return !closingDaysOfYear.contains(day) && !additionalHolidays.contains(day);
    }

    /** First business day strictly after the given one. */
    public LocalDate nextBusinessDay(LocalDate day) {
        LocalDate candidate = day.plusDays(1);
        while (!isBusinessDay(candidate)) {
            candidate = candidate.plusDays(1);
        }
        return candidate;
    }

    /**
     * A transfer submitted on a business day up to the cut-off time (inclusive)
     * is executed the same day; otherwise on the next business day.
     */
    public LocalDate executionDate(LocalDateTime submittedAt) {
        LocalDate day = submittedAt.toLocalDate();
        boolean withinCutOff = !submittedAt.toLocalTime().isAfter(cutOffTime);
        if (isBusinessDay(day) && withinCutOff) {
            return day;
        }
        return nextBusinessDay(day);
    }

    public static Set<LocalDate> targetClosingDays(int year) {
        LocalDate easter = easterSunday(year);
        return Set.of(
                LocalDate.of(year, 1, 1),
                easter.minusDays(2),
                easter.plusDays(1),
                LocalDate.of(year, 5, 1),
                LocalDate.of(year, 12, 25),
                LocalDate.of(year, 12, 26));
    }

    /** Easter Sunday in the Gregorian calendar (Meeus/Jones/Butcher algorithm). */
    public static LocalDate easterSunday(int year) {
        int a = year % 19;
        int b = year / 100;
        int c = year % 100;
        int d = b / 4;
        int e = b % 4;
        int f = (b + 8) / 25;
        int g = (b - f + 1) / 3;
        int h = (19 * a + b - d - g + 15) % 30;
        int i = c / 4;
        int k = c % 4;
        int l = (32 + 2 * e + 2 * i - h - k) % 7;
        int m = (a + 11 * h + 22 * l) / 451;
        int month = (h + l - 7 * m + 114) / 31;
        int day = ((h + l - 7 * m + 114) % 31) + 1;
        return LocalDate.of(year, month, day);
    }

    public LocalTime cutOffTime() {
        return cutOffTime;
    }
}
