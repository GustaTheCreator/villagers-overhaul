package io.github.gustathecreator.villagersoverhaul.village;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class PopulationGrowthTest {
    private static final VillageStats ROOMY = new VillageStats(4, 6, 4);

    @Test
    void growsWhenRoomFoodAndTime() {
        assertTrue(PopulationGrowth.shouldGrow(ROOMY, 16, 10, 7, 3));
    }

    @Test
    void waitsForTheInterval() {
        assertFalse(PopulationGrowth.shouldGrow(ROOMY, 16, 9, 7, 3));
    }

    @Test
    void needsSpareBedFoodAndTwoVillagers() {
        assertFalse(PopulationGrowth.shouldGrow(new VillageStats(4, 4, 4), 16, 10, 0, 3));
        assertFalse(PopulationGrowth.shouldGrow(ROOMY, 15, 10, 0, 3));
        assertFalse(PopulationGrowth.shouldGrow(new VillageStats(1, 3, 1), 99, 10, 0, 3));
    }

    @Test
    void zeroDisablesGrowth() {
        assertFalse(PopulationGrowth.shouldGrow(ROOMY, 99, 100, 0, 0));
    }
}
