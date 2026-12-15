package io.github.gustathecreator.villagersoverhaul.work;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class WorkFilterTest {
    @Test
    void particlePercentScalesCount() {
        assertEquals(0, WorkFilter.scaled(10, 0));
        assertEquals(0, WorkFilter.scaled(10, -5));
        assertEquals(5, WorkFilter.scaled(10, 50));
        assertEquals(10, WorkFilter.scaled(10, 100));
        assertEquals(10, WorkFilter.scaled(10, 250)); // clamped at 100
    }

    @Test
    void atLeastOneParticleWhileAboveZero() {
        assertEquals(1, WorkFilter.scaled(1, 1));
        assertEquals(1, WorkFilter.scaled(3, 10));
    }

    @Test
    void listParsesCommaSeparatedPathsIgnoringCaseAndSpaces() {
        assertTrue(WorkFilter.inList("butcher,mason", "butcher"));
        assertTrue(WorkFilter.inList("butcher, mason", "mason"));
        assertTrue(WorkFilter.inList("Butcher", "butcher"));
        assertTrue(WorkFilter.inList("butcher", "BUTCHER"));
        assertFalse(WorkFilter.inList("butcher,mason", "fletcher"));
        assertFalse(WorkFilter.inList("", "butcher"));
    }
}
