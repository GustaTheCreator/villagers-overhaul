package io.github.gustathecreator.villagersoverhaul.building;

import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * A building as plain text: a palette (one character to a block state string) and layers, bottom first,
 * each a list of rows (north to south) of characters (west to east). A character missing from the palette
 * leaves the world untouched; "minecraft:air" clears. Pure data, unit-tested.
 */
public final class Blueprint {
    public record Step(int dx, int dy, int dz, String state) {}

    private final String name;
    private final List<Step> steps = new ArrayList<>();
    private final int width;
    private final int depth;
    private final int height;

    private Blueprint(String name, List<Step> steps, int width, int depth, int height) {
        this.name = name;
        this.steps.addAll(steps);
        this.width = width;
        this.depth = depth;
        this.height = height;
    }

    public static Blueprint parse(String name, Map<Character, String> palette, List<List<String>> layers) {
        List<Step> steps = new ArrayList<>();
        int width = 0;
        int depth = 0;
        for (int y = 0; y < layers.size(); y++) {
            List<String> rows = layers.get(y);
            depth = Math.max(depth, rows.size());
            for (int z = 0; z < rows.size(); z++) {
                String row = rows.get(z);
                width = Math.max(width, row.length());
                for (int x = 0; x < row.length(); x++) {
                    String state = palette.get(row.charAt(x));
                    if (state != null) {
                        steps.add(new Step(x, y, z, state));
                    }
                }
            }
        }
        return new Blueprint(name, steps, width, depth, layers.size());
    }

    public static Blueprint fromJson(String name, JsonObject json) {
        Map<Character, String> palette = new HashMap<>();
        for (var e : json.getAsJsonObject("palette").entrySet()) {
            if (e.getKey().length() != 1) {
                throw new IllegalArgumentException(name + ": palette key must be one character: " + e.getKey());
            }
            palette.put(e.getKey().charAt(0), e.getValue().getAsString());
        }
        List<List<String>> layers = new ArrayList<>();
        for (var layer : json.getAsJsonArray("layers")) {
            List<String> rows = new ArrayList<>();
            layer.getAsJsonArray().forEach(r -> rows.add(r.getAsString()));
            layers.add(rows);
        }
        return parse(name, palette, layers);
    }

    /** Items needed, by block id (no state), counting beds and doors once. Air is free. */
    public Map<String, Integer> cost() {
        Map<String, Integer> out = new java.util.TreeMap<>();
        for (Step st : steps) {
            String s = st.state();
            if (s.contains("part=head") || s.contains("half=upper") || s.equals("minecraft:air")) {
                continue;
            }
            addCost(out, s);
        }
        return out;
    }

    /** Counts one step by the item that pays for it: crops cost their seed, water and lava are free. */
    private static void addCost(Map<String, Integer> out, String state) {
        int i = state.indexOf('[');
        String id = i < 0 ? state : state.substring(0, i);
        id = switch (id) {
            case "minecraft:water", "minecraft:lava" -> null;
            case "minecraft:wheat" -> "minecraft:wheat_seeds";
            case "minecraft:carrots" -> "minecraft:carrot";
            case "minecraft:potatoes" -> "minecraft:potato";
            case "minecraft:beetroots" -> "minecraft:beetroot_seeds";
            default -> id;
        };
        if (id != null) {
            out.merge(id, 1, Integer::sum);
        }
    }

    /** Items still needed from step {@code from} on, by block id after the biome style swap. Same rules as {@link #cost()}. */
    public Map<String, Integer> remainingCost(int from, String style) {
        Map<String, Integer> out = new java.util.TreeMap<>();
        for (int n = Math.max(0, from); n < steps.size(); n++) {
            String s = BiomeStyle.substitute(style, steps.get(n).state());
            if (s.contains("part=head") || s.contains("half=upper") || s.equals("minecraft:air")) {
                continue;
            }
            addCost(out, s);
        }
        return out;
    }

    public String name() {
        return name;
    }

    public List<Step> steps() {
        return steps;
    }

    public int width() {
        return width;
    }

    public int depth() {
        return depth;
    }

    public int height() {
        return height;
    }
}
