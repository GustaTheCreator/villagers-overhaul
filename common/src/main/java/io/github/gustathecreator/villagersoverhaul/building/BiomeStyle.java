package io.github.gustathecreator.villagersoverhaul.building;

/** Swaps a blueprint's oak materials for the wood of the local biome. Pure, unit-tested. */
public final class BiomeStyle {
    private static final String OAK = "minecraft:oak_";

    private BiomeStyle() {}

    /** Wood prefix for a biome id path such as "desert" or "snowy_taiga". */
    public static String wood(String biomePath) {
        if (biomePath.contains("cherry")) {
            return "minecraft:cherry_";
        }
        if (biomePath.contains("desert") || biomePath.contains("badlands") || biomePath.contains("savanna")) {
            return "minecraft:acacia_";
        }
        if (biomePath.contains("taiga") || biomePath.contains("snowy") || biomePath.equals("grove") || biomePath.contains("frozen")) {
            return "minecraft:spruce_";
        }
        if (biomePath.contains("jungle")) {
            return "minecraft:jungle_";
        }
        if (biomePath.contains("birch")) {
            return "minecraft:birch_";
        }
        if (biomePath.contains("mangrove") || biomePath.contains("swamp")) {
            return "minecraft:mangrove_";
        }
        return OAK;
    }

    /** The block state string for this biome: "minecraft:oak_door[half=lower]" becomes "minecraft:spruce_door[half=lower]" in a taiga. */
    public static String substitute(String biomePath, String state) {
        String wood = wood(biomePath);
        return state.startsWith(OAK) ? wood + state.substring(OAK.length()) : state;
    }

    /** Blueprint variant suffix for a biome: "_arid", "_badlands", "_snowy", "_jungle", "_swamp", "_cherry" or "" (the plain blueprint). Pure. */
    public static String variant(String biomePath) {
        if (biomePath.contains("cherry")) {
            return "_cherry"; // before "grove": cherry_grove is not snowy
        }
        if (biomePath.contains("badlands")) {
            return "_badlands";
        }
        if (biomePath.contains("desert") || biomePath.contains("savanna")) {
            return "_arid";
        }
        if (biomePath.contains("snowy") || biomePath.contains("frozen") || biomePath.equals("grove") || biomePath.contains("ice")) {
            return "_snowy";
        }
        if (biomePath.contains("jungle") || biomePath.contains("bamboo")) {
            return "_jungle";
        }
        if (biomePath.contains("mangrove") || biomePath.contains("swamp")) {
            return "_swamp";
        }
        return "";
    }
}
