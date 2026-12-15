package io.github.gustathecreator.villagersoverhaul.building;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class BuildingTest {
    @Test
    void parsesLayersRowsAndSkipsUnknownCharacters() {
        Blueprint b = Blueprint.parse("t", java.util.Map.of('P', "minecraft:oak_planks", '.', "minecraft:air"), java.util.List.of(java.util.List.of("PP", "P "), java.util.List.of("..", "..")));
        assertEquals(2, b.width());
        assertEquals(2, b.depth());
        assertEquals(2, b.height());
        assertEquals(7, b.steps().size()); // one ' ' skipped
        assertEquals(new Blueprint.Step(0, 1, 1, "minecraft:air"), b.steps().get(b.steps().size() - 2));
    }

    @Test
    void biomesSwapOakForLocalWood() {
        assertEquals("minecraft:spruce_door[half=lower]", BiomeStyle.substitute("snowy_taiga", "minecraft:oak_door[half=lower]"));
        assertEquals("minecraft:acacia_planks", BiomeStyle.substitute("desert", "minecraft:oak_planks"));
        assertEquals("minecraft:oak_planks", BiomeStyle.substitute("plains", "minecraft:oak_planks"));
        assertEquals("minecraft:glass_pane", BiomeStyle.substitute("desert", "minecraft:glass_pane"));
    }

    @Test
    void costCountsBedsAndDoorsOnce() {
        Blueprint b = Blueprint.parse("t", java.util.Map.of('P', "minecraft:oak_planks", 'B', "minecraft:red_bed[part=foot]", 'H', "minecraft:red_bed[part=head]", 'D', "minecraft:oak_door[half=lower]", 'U', "minecraft:oak_door[half=upper]", '.', "minecraft:air"),
                java.util.List.of(java.util.List.of("PPBH.", "DU...")));
        assertEquals(java.util.Map.of("minecraft:oak_planks", 2, "minecraft:red_bed", 1, "minecraft:oak_door", 1), b.cost());
    }

    @Test
    void siteFinderPrefersNearRingsAndFlatGround() {
        var c = SiteFinder.candidates(100, 100);
        assertEquals(32, c.size());
        assertEquals(88, c.get(0)[0]);
        assertEquals(88, c.get(0)[1]);
        org.junit.jupiter.api.Assertions.assertTrue(SiteFinder.flat(64, 65, 66));
        org.junit.jupiter.api.Assertions.assertFalse(SiteFinder.flat(64, 67));
        org.junit.jupiter.api.Assertions.assertTrue(SiteFinder.overlaps(0, 0, 5, 5, 5, 0, 5, 5));
        org.junit.jupiter.api.Assertions.assertFalse(SiteFinder.overlaps(0, 0, 5, 5, 6, 0, 5, 5));
    }
}
