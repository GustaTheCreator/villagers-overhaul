package io.github.gustathecreator.villagersoverhaul.building;

/**
 * Order of a village's projects: beds first, then food, then everything else. Repair of damage runs
 * before any project in the daily tick, so it comes first of all.
 */
public final class Priority {
    public static final int BEDS = 0;
    public static final int FOOD = 1;
    public static final int OTHER = 2;

    private Priority() {}

    /**
     * Rank given what the village lacks: a hut when beds are short comes first, a farm plot when food is short
     * comes next (first when beds are fine), anything else third, and a hut or plot nobody needs goes last. Lower goes first.
     */
    public static int rank(String blueprint, boolean bedsShort, boolean foodShort) {
        return switch (rank(blueprint)) {
            case BEDS -> bedsShort ? 0 : 3;
            case FOOD -> foodShort ? (bedsShort ? 1 : 0) : 3;
            default -> bedsShort ? 2 : 1;
        };
    }

    /** The village's sites in the order they should be worked on now. */
    public static java.util.List<BuildSite> order(net.minecraft.server.level.ServerLevel level, io.github.gustathecreator.villagersoverhaul.village.VillageRegistry reg,
            io.github.gustathecreator.villagersoverhaul.village.Village village) {
        var sites = reg.buildSitesOf(village);
        if (sites.size() < 2) {
            return sites;
        }
        var stats = io.github.gustathecreator.villagersoverhaul.village.VillageStats.compute(level, village);
        var stock = io.github.gustathecreator.villagersoverhaul.board.BoardStock.view(level, reg, village);
        boolean foodShort = stats.population() * io.github.gustathecreator.villagersoverhaul.village.VillageNeeds.FOOD_PER_VILLAGER
                > io.github.gustathecreator.villagersoverhaul.village.VillageNeeds.food(stock);
        boolean bedsShort = stats.bedShortage() > 0;
        var out = new java.util.ArrayList<>(sites);
        out.sort(java.util.Comparator.comparingInt(x -> rank(x.blueprint, bedsShort, foodShort)));
        return out;
    }

    /** Rank of a blueprint name; biome variants (hut_arid) rank like their plain blueprint. Lower goes first. */
    public static int rank(String blueprint) {
        if (blueprint.equals(AutoBuild.HOUSE) || blueprint.startsWith(AutoBuild.HOUSE + "_")) {
            return BEDS;
        }
        if (blueprint.equals(AutoBuild.FARM) || blueprint.startsWith(AutoBuild.FARM + "_")) {
            return FOOD;
        }
        return OTHER;
    }
}
