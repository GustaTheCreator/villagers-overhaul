package io.github.gustathecreator.villagersoverhaul.calendar;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class CalendarTest {
    @Test
    void firstDayIsDayOneOfYearOne() {
        var d = Calendar.at(0, 7, 28, 12);
        assertEquals(1, d.year());
        assertEquals(1, d.month());
        assertEquals(1, d.dayOfMonth());
        assertEquals(1, d.dayOfWeek());
    }

    @Test
    void monthAndYearRoll() {
        assertEquals(2, Calendar.at(28L * 24000, 7, 28, 12).month());
        var d = Calendar.at(28L * 12 * 24000, 7, 28, 12);
        assertEquals(2, d.year());
        assertEquals(1, d.month());
    }

    @Test
    void weekWraps() {
        assertEquals(1, Calendar.at(7L * 24000, 7, 28, 12).dayOfWeek());
        assertEquals(7, Calendar.at(6L * 24000 + 23999, 7, 28, 12).dayOfWeek());
    }

    @Test
    void negativeTimeStaysValid() {
        var d = Calendar.at(-1, 7, 28, 12);
        assertEquals(28, d.dayOfMonth());
        assertEquals(12, d.month());
    }
}
