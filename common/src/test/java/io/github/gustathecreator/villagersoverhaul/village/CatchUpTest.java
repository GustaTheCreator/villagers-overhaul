package io.github.gustathecreator.villagersoverhaul.village;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class CatchUpTest {
    @Test
    void consecutiveOrSameDayMissesNothing() {
        assertEquals(0, CatchUp.missedDays(5, 5));
        assertEquals(0, CatchUp.missedDays(5, 4));
    }

    @Test
    void countsSkippedDaysAndCaps() {
        assertEquals(3, CatchUp.missedDays(9, 5));
        assertEquals(CatchUp.MAX_DAYS, CatchUp.missedDays(1000, 5));
        assertEquals(0, CatchUp.missedDays(2, 5)); // time went backwards
    }

    @Test
    void foodScalesWithFarmersAndDays() {
        assertEquals(48, CatchUp.farmFood(2, 3));
        assertEquals(0, CatchUp.farmFood(0, 9));
    }
}
