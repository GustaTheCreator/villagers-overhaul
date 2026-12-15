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

    @Test
    void itemNeedsFoodSitesAndHut() {
        var stock = new VillageStock();
        stock.add("minecraft:bread", 4);
        stock.add("minecraft:oak_planks", 10);
        var stats = new VillageStats(3, 2, 2); // 1 bed short, food 12 wanted
        var site = new java.util.TreeMap<String, Integer>(java.util.Map.of("minecraft:oak_planks", 14, "minecraft:glass_pane", 2));
        var hut = java.util.Map.of("minecraft:oak_planks", 30);
        var needs = VillageNeeds.items(stats, stock, java.util.List.of(site), hut, 6);
        // food 8 short; the site lacks 2 panes and 4 planks; the hut is ignored while a site is under way
        assertEquals("[ItemNeed[item=minecraft:bread, amount=8], ItemNeed[item=minecraft:glass_pane, amount=2], ItemNeed[item=minecraft:oak_planks, amount=4]]", needs.toString());
    }

    @Test
    void hutMaterialsWhenBedsShortAndNoSite() {
        var stock = new VillageStock();
        stock.add("minecraft:bread", 99);
        var needs = VillageNeeds.items(new VillageStats(3, 2, 2), stock, java.util.List.of(), java.util.Map.of("minecraft:oak_planks", 30), 6);
        assertEquals(1, needs.size());
        assertEquals(30, needs.get(0).amount());
        assertTrue(VillageNeeds.items(new VillageStats(3, 3, 3), stock, java.util.List.of(), java.util.Map.of("minecraft:oak_planks", 30), 6).isEmpty());
    }

    @Test
    void cutToCap() {
        var stock = new VillageStock();
        var cost = new java.util.TreeMap<String, Integer>();
        for (int i = 0; i < 9; i++) {
            cost.put("minecraft:item" + i, 1);
        }
        assertEquals(6, VillageNeeds.items(new VillageStats(0, 0, 0), stock, java.util.List.of(cost), null, 6).size());
    }
}
