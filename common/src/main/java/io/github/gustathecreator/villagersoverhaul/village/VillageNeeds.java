package io.github.gustathecreator.villagersoverhaul.village;

import java.util.ArrayList;
import java.util.List;

/** What a village lacks, derived from its statistics and stock. Pure. */
public final class VillageNeeds {
    /** Provisional: food items wanted per villager before the village counts as short of food. */
    public static final int FOOD_PER_VILLAGER = 4;
    public static final List<String> FOOD = List.of("minecraft:bread", "minecraft:carrot", "minecraft:potato", "minecraft:beetroot", "minecraft:baked_potato");

    public record Need(String what, int amount) {
        @Override
        public String toString() {
            return what + " x" + amount;
        }
    }

    private VillageNeeds() {}

    public static int food(VillageStock stock) {
        return FOOD.stream().mapToInt(stock::count).sum();
    }

    public static List<Need> of(VillageStats stats, VillageStock stock) {
        var out = new ArrayList<Need>();
        if (stats.bedShortage() > 0) {
            out.add(new Need("bed", stats.bedShortage()));
        }
        int foodShort = stats.population() * FOOD_PER_VILLAGER - food(stock);
        if (foodShort > 0) {
            out.add(new Need("food", foodShort));
        }
        return out;
    }
}
