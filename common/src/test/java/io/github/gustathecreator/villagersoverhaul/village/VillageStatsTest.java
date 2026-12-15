package io.github.gustathecreator.villagersoverhaul.village;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class VillageStatsTest {
    @Test
    void countsHomelessAndShortage() {
        var s = new VillageStats(10, 7, 7);
        assertEquals(3, s.homeless());
        assertEquals(0, s.spareBeds());
        assertEquals(3, s.bedShortage());
        assertTrue(s.lines().contains("Needs: 3 more beds"));
    }

    @Test
    void spareBedsNoNeeds() {
        var s = new VillageStats(4, 6, 4);
        assertEquals(2, s.spareBeds());
        assertEquals(0, s.bedShortage());
        assertEquals(2, s.lines().size());
    }
}
