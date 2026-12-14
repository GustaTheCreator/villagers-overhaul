package io.github.gustathecreator.villagersoverhaul.village;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class VillageNeedsTest {
    @Test
    void takeOnlyWhatIsThere() {
        var s = new VillageStock();
        s.add("minecraft:bread", 5);
        assertFalse(s.take("minecraft:bread", 6));
        assertEquals(5, s.count("minecraft:bread"));
        assertTrue(s.take("minecraft:bread", 5));
        assertEquals(0, s.count("minecraft:bread"));
        assertTrue(s.view().isEmpty());
    }

    @Test
    void needsBedsAndFood() {
        var stock = new VillageStock();
        stock.add("minecraft:bread", 4);
        var needs = VillageNeeds.of(new VillageStats(3, 2, 2), stock);
        assertEquals("[bed x1, food x8]", needs.toString());
    }

    @Test
    void wellSuppliedVillageNeedsNothing() {
        var stock = new VillageStock();
        stock.add("minecraft:carrot", 40);
        assertTrue(VillageNeeds.of(new VillageStats(3, 4, 3), stock).isEmpty());
    }
}
