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

    @Test
    void biomeVariantsCoverEveryStyleAndCherryGroveIsNotSnowy() {
        assertEquals("_badlands", BiomeStyle.variant("eroded_badlands"));
        assertEquals("_arid", BiomeStyle.variant("savanna_plateau"));
        assertEquals("_cherry", BiomeStyle.variant("cherry_grove"));
        assertEquals("minecraft:cherry_", BiomeStyle.wood("cherry_grove"));
        assertEquals("_snowy", BiomeStyle.variant("grove"));
        assertEquals("_jungle", BiomeStyle.variant("bamboo_jungle"));
        assertEquals("_swamp", BiomeStyle.variant("mangrove_swamp"));
        assertEquals("minecraft:cherry_door", BiomeStyle.substitute("cherry_grove", "minecraft:oak_door"));
    }

    private static java.util.Map<String, Blueprint> shipped() throws Exception {
        var dir = java.nio.file.Path.of(BuildingTest.class.getResource("/data/villagers_overhaul/blueprints").toURI());
        var out = new java.util.TreeMap<String, Blueprint>();
        try (var files = java.nio.file.Files.list(dir)) {
            for (var f : files.toList()) {
                String name = f.getFileName().toString().replace(".json", "");
                out.put(name, Blueprint.fromJson(name, com.google.gson.JsonParser.parseString(java.nio.file.Files.readString(f)).getAsJsonObject()));
            }
        }
        return out;
    }

    @Test
    void everyShippedBlueprintParsesAndVariantsKeepTheFootprint() throws Exception {
        var all = shipped();
        org.junit.jupiter.api.Assertions.assertTrue(all.containsKey("hut") && all.containsKey("farm_plot"));
        for (var e : all.entrySet()) {
            String base = e.getKey().replaceAll("_(arid|badlands|snowy|jungle|swamp|cherry)$", "");
            org.junit.jupiter.api.Assertions.assertTrue(all.containsKey(base), e.getKey() + " has no plain blueprint to fall back to");
            assertEquals(all.get(base).width(), e.getValue().width(), e.getKey() + " width");
            assertEquals(all.get(base).depth(), e.getValue().depth(), e.getKey() + " depth");
            assertEquals(all.get(base).steps().size(), e.getValue().steps().size(), e.getKey() + " step count");
        }
    }

    @Test
    void everyHutVariantHasOneBedAndOneDoor() throws Exception {
        for (var e : shipped().entrySet()) {
            if (!e.getKey().startsWith("hut")) {
                continue;
            }
            long beds = e.getValue().steps().stream().filter(s -> s.state().contains("_bed") && s.state().contains("part=foot")).count();
            long doors = e.getValue().steps().stream().filter(s -> s.state().contains("_door") && s.state().contains("half=lower")).count();
            assertEquals(1, beds, e.getKey() + " beds");
            assertEquals(1, doors, e.getKey() + " doors");
        }
    }

    @Test
    void mushroomAndNetherBiomesFallBackToPlainOak() {
        for (String b : java.util.List.of("mushroom_fields", "nether_wastes", "crimson_forest", "warped_forest", "basalt_deltas")) {
            assertEquals("minecraft:oak_", BiomeStyle.wood(b), b);
            assertEquals("", BiomeStyle.variant(b), b);
            assertEquals("minecraft:oak_planks", BiomeStyle.substitute(b, "minecraft:oak_planks"), b);
        }
    }

    @Test
    void levellingStopsAtFourBlocksOfHeightDifference() {
        assertEquals(4, SiteFinder.MAX_LEVELLED);
        org.junit.jupiter.api.Assertions.assertTrue(SiteFinder.flatWithin(SiteFinder.MAX_LEVELLED, 64, 68));
        org.junit.jupiter.api.Assertions.assertFalse(SiteFinder.flatWithin(SiteFinder.MAX_LEVELLED, 64, 69));
    }

    @Test
    void badBlueprintJsonThrowsInsteadOfLoading() {
        org.junit.jupiter.api.Assertions.assertThrows(RuntimeException.class, () -> Blueprint.fromJson("x", com.google.gson.JsonParser.parseString("{\"layers\": []}").getAsJsonObject()));
        org.junit.jupiter.api.Assertions.assertThrows(RuntimeException.class, () -> Blueprint.fromJson("x", com.google.gson.JsonParser.parseString("{\"palette\": {\"ab\": \"minecraft:dirt\"}, \"layers\": []}").getAsJsonObject()));
        org.junit.jupiter.api.Assertions.assertThrows(RuntimeException.class, () -> Blueprint.fromJson("x", com.google.gson.JsonParser.parseString("{\"palette\": {}}").getAsJsonObject()));
    }
}
