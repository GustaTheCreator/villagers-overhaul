package io.github.gustathecreator.villagersoverhaul.building;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ObsoleteTest {
    @Test
    void occupancyResetsTheCounterElseOneMoreEmptyDay() {
        assertEquals(0, Obsolete.next(5, true));
        assertEquals(4, Obsolete.next(3, false));
        assertEquals(1, Obsolete.next(0, false));
    }

    @Test
    void obsoleteOnceCounterReachesTheSetting() {
        assertFalse(Obsolete.is(6, 7));
        assertTrue(Obsolete.is(7, 7));
        assertTrue(Obsolete.is(9, 7));
    }

    @Test
    void zeroSettingNeverMarksObsolete() {
        assertFalse(Obsolete.is(100, 0));
    }
}
