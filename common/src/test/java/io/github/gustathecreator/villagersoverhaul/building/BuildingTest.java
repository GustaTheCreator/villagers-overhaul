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
}
