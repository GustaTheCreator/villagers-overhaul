package io.github.gustathecreator.villagersoverhaul.village;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class StarvationTest {
    @Test
    void hungerCountsConsecutiveDaysAndResets() {
        assertEquals(3, Starvation.nextHungryDays(2, true));
        assertEquals(0, Starvation.nextHungryDays(2, false));
    }

    @Test
    void starvesAtLimitOnly() {
        assertFalse(Starvation.starves(4, 5));
        assertTrue(Starvation.starves(5, 5));
        assertFalse(Starvation.starves(99, 0)); // 0 = off
    }
}
