package io.github.gustathecreator.villagersoverhaul.routine;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class RestDayTest {
    @Test
    void lastDayOfWeekRests() {
        assertFalse(DailyRoutine.isRestDay(5 * 24000L, 7));
        assertTrue(DailyRoutine.isRestDay(6 * 24000L + 100, 7));
        assertFalse(DailyRoutine.isRestDay(7 * 24000L, 7));
        assertTrue(DailyRoutine.isRestDay(13 * 24000L, 7));
    }

    @Test
    void shortWeeksNeverRest() {
        assertFalse(DailyRoutine.isRestDay(0, 1));
        assertFalse(DailyRoutine.isRestDay(0, 0));
    }

    @Test
    void gatheringOnlyInWindowOnRestDay() {
        long rest = 6 * 24000L;
        assertFalse(DailyRoutine.gathering(rest + 3999, 7));
        assertTrue(DailyRoutine.gathering(rest + 4000, 7));
        assertFalse(DailyRoutine.gathering(rest + 11000, 7));
        assertFalse(DailyRoutine.gathering(5 * 24000L + 5000, 7));
    }
}
