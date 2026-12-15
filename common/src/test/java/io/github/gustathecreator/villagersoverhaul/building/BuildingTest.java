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

    @Test
    void rotationTurnsFrontTowardRoad() {
        assertEquals(0, SiteFinder.quarterTurns(0, 5)); // road south: front stays south
        assertEquals(2, SiteFinder.quarterTurns(1, -5));
        assertEquals(1, SiteFinder.quarterTurns(-5, 1)); // road west
        assertEquals(3, SiteFinder.quarterTurns(5, 1));
        // door at the south middle of 5x5 (2,4): after one clockwise turn it is on the west edge (0,2)
        assertEquals(java.util.List.of(0, 2), java.util.stream.IntStream.of(SiteFinder.rotate(2, 4, 5, 5, 1)).boxed().toList());
        assertEquals(java.util.List.of(4, 2), java.util.stream.IntStream.of(SiteFinder.rotate(2, 4, 5, 5, 3)).boxed().toList());
        assertEquals(java.util.List.of(2, 0), java.util.stream.IntStream.of(SiteFinder.rotate(2, 4, 5, 5, 2)).boxed().toList());
    }

    @Test
    void plotsFollowPopulationAndBedsComeFirst() {
        assertEquals(1, AutoBuild.plotsWanted(1));
        assertEquals(1, AutoBuild.plotsWanted(4));
        assertEquals(2, AutoBuild.plotsWanted(5));
        assertEquals("hut", AutoBuild.choose(1, true, 8, 0));
        assertEquals("farm_plot", AutoBuild.choose(0, true, 8, 1));
        assertEquals(null, AutoBuild.choose(0, true, 8, 2));
        assertEquals(null, AutoBuild.choose(0, false, 8, 0));
    }

    @Test
    void biomeVariants() {
        assertEquals("_arid", BiomeStyle.variant("desert"));
        assertEquals("_snowy", BiomeStyle.variant("snowy_plains"));
        assertEquals("", BiomeStyle.variant("plains"));
    }
}
