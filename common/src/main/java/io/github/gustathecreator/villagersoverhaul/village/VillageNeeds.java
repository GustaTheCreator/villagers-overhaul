package io.github.gustathecreator.villagersoverhaul.village;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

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

    /** A concrete item the village lacks, for the board. */
    public record ItemNeed(String item, int amount) {}

    private VillageNeeds() {}

    /**
     * The items to show on the board, most urgent first: food, then what build sites still lack, then the materials of a
     * new hut while beds are short. Needs for the same item add up; the list is cut to {@code cap}. Pure.
     * @param siteCosts remaining cost of each build site under way
     * @param hutCost cost of a new bed house, or null when none is wanted
     */
    public static List<ItemNeed> items(VillageStats stats, VillageStock stock, List<Map<String, Integer>> siteCosts, Map<String, Integer> hutCost, int cap) {
        Map<String, Integer> want = new LinkedHashMap<>();
        int foodShort = stats.population() * FOOD_PER_VILLAGER - food(stock);
        if (foodShort > 0) {
            want.merge(FOOD.get(0), foodShort, Integer::sum);
        }
        for (var cost : siteCosts) {
            cost.forEach((k, v) -> want.merge(k, v, Integer::sum));
        }
        if (hutCost != null && stats.bedShortage() > 0 && siteCosts.isEmpty()) {
            hutCost.forEach((k, v) -> want.merge(k, v, Integer::sum));
        }
        var out = new ArrayList<ItemNeed>();
        want.forEach((item, amount) -> {
            int lack = amount - (item.equals(FOOD.get(0)) ? 0 : stock.count(item)); // food already netted above
            if (lack > 0 && out.size() < cap) {
                out.add(new ItemNeed(item, lack));
            }
        });
        return out;
    }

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
