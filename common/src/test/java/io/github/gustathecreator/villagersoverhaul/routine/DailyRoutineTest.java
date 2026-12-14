package io.github.gustathecreator.villagersoverhaul.routine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class DailyRoutineTest {
    @Test
    void phasesFollowTheVanillaWindows() {
        assertEquals(DailyRoutine.BREAKFAST, DailyRoutine.at(0));
        assertEquals(DailyRoutine.BREAKFAST, DailyRoutine.at(1999));
        assertEquals(DailyRoutine.WORK, DailyRoutine.at(2000));
        assertEquals(DailyRoutine.SOCIALISE, DailyRoutine.at(9000));
        assertEquals(DailyRoutine.DINNER, DailyRoutine.at(11000));
        assertEquals(DailyRoutine.SLEEP, DailyRoutine.at(12000));
        assertEquals(DailyRoutine.SLEEP, DailyRoutine.at(23999));
    }

    @Test
    void wrapsAroundAndHandlesDayCounts() {
        assertEquals(DailyRoutine.BREAKFAST, DailyRoutine.at(24000));
        assertEquals(DailyRoutine.WORK, DailyRoutine.at(5L * 24000 + 3000));
    }

    @Test
    void onlyBreakfastAndDinnerAreMeals() {
        assertTrue(DailyRoutine.BREAKFAST.isMeal());
        assertTrue(DailyRoutine.DINNER.isMeal());
        assertFalse(DailyRoutine.WORK.isMeal());
        assertFalse(DailyRoutine.SLEEP.isMeal());
    }
}
