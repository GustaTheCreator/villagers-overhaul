package io.github.gustathecreator.villagersoverhaul.village;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class AgeingTest {
    @Test
    void oldAtLimitOnlyWhenEnabled() {
        assertFalse(Ageing.tooOld(0, 1000, 0));
        assertFalse(Ageing.tooOld(10, 109, 100));
        assertTrue(Ageing.tooOld(10, 110, 100));
    }
}
