package io.github.gustathecreator.villagersoverhaul.building;

import io.github.gustathecreator.villagersoverhaul.Settings;
import io.github.gustathecreator.villagersoverhaul.board.BoardStock;
import io.github.gustathecreator.villagersoverhaul.village.Village;
import io.github.gustathecreator.villagersoverhaul.village.VillageNeeds;
import io.github.gustathecreator.villagersoverhaul.village.VillageRegistry;
import io.github.gustathecreator.villagersoverhaul.village.VillageStats;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Needs-driven building: a village with a standing board, a bed shortage, no site under way and the
 * materials for a hut in its stock starts one on flat ground near its centre. At most one auto site at a time.
 */
public final class AutoBuild {
    public static final String HOUSE = "hut";
    public static final String FARM = "farm_plot";
    /** One farm plot feeds about this many villagers; a village wants ceil(population / this) plots. */
    public static final int VILLAGERS_PER_PLOT = 4;

    private AutoBuild() {}

    /** Plots a village of this population wants. Pure. */
    public static int plotsWanted(int population) {
        return (population + VILLAGERS_PER_PLOT - 1) / VILLAGERS_PER_PLOT;
    }

    /** Which blueprint the village needs next, or null. Beds first, then farm plots while food is short and plots are below the ratio. Pure. */
    public static String choose(int bedShortage, boolean foodShort, int population, int plotsBuilt) {
        if (bedShortage > 0) {
            return HOUSE;
        }
        return foodShort && plotsBuilt < plotsWanted(population) ? FARM : null;
    }

    /** Returns the new site, or null when nothing was started. */
    public static BuildSite tick(ServerLevel level, VillageRegistry reg, Village village) {
        return tick(level, reg, village, null);
    }

    /** As {@link #tick(ServerLevel, VillageRegistry, Village)} with given stats (null = measure them); lets tests fix the shortage. */
    public static BuildSite tick(ServerLevel level, VillageRegistry reg, Village village, VillageStats stats) {
        if (!Settings.autoBuild || reg.buildSitesOf(village).size() >= Math.max(1, Settings.maxSites)) {
            return null;
        }
        BlockPos board = reg.boardOf(village);
        if (board == null || !level.isLoaded(board)) {
            return null;
        }
        if (stats == null) {
            stats = VillageStats.compute(level, village);
        }
        var stock = BoardStock.view(level, reg, village);
        boolean foodShort = stats.population() * VillageNeeds.FOOD_PER_VILLAGER > VillageNeeds.food(stock);
        String name = choose(stats.bedShortage(), foodShort, stats.population(), reg.builtCount(village, FARM));
        Blueprint bp = name == null ? null : Blueprints.get(name);
        if (bp == null) {
            return null;
        }
        BlockPos c = village.center();
        for (int[] at : SiteFinder.candidates(c.getX(), c.getZ())) {
            if (fits(level, reg, village, bp, at[0], at[1])) {
                String style = Construction.styleAt(level, bp, at[0], at[1]);
                String variant = Blueprints.variantName(name, style);
                Blueprint use = Blueprints.get(variant);
                for (var need : use.cost().entrySet()) {
                    if (stock.count(BiomeStyle.substitute(style, need.getKey())) < need.getValue()) {
                        return null; // flat spot found but not enough material: wait
                    }
                }
                return Construction.start(level, reg, variant, at[0], at[1]);
            }
        }
        return null;
    }

    /** Nothing solid above the footprint's lowest floor (cave roofs, overhangs) up to the building's height. */
    private static boolean roofFree(ServerLevel level, int x, int z, int w, int d, int[] heights) {
        int floor = Integer.MAX_VALUE;
        for (int h : heights) {
            floor = Math.min(floor, h);
        }
        for (int dx = 0; dx < w; dx += 3) {
            for (int dz = 0; dz < d; dz += 3) {
                int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x + dx, z + dz);
                if (top > floor + MAX_BUILDING_HEIGHT) {
                    return false; // something solid stands over the footprint
                }
            }
        }
        return true;
    }

    private static final int MAX_BUILDING_HEIGHT = 8;

    public static boolean fits(ServerLevel level, VillageRegistry reg, Village village, Blueprint bp, int x, int z) {
        int w = Math.max(bp.width(), bp.depth()); // rotation may swap the sides
        int d = w;
        int[][] pts = {{x, z}, {x + w - 1, z}, {x, z + d - 1}, {x + w - 1, z + d - 1}, {x + w / 2, z + d / 2}};
        int[] hs = new int[pts.length];
        for (int i = 0; i < pts.length; i++) {
            if (!level.isLoaded(new BlockPos(pts[i][0], level.getMinBuildHeight(), pts[i][1]))) {
                return false;
            }
            hs[i] = Terrain.surface(level, pts[i][0], pts[i][1]);
        }
        // every second column of the footprint must stand on natural, dry, non-ice ground: no lakes, no ice, nobody's building
        for (int dx = 0; dx < w; dx += 2) {
            for (int dz = 0; dz < d; dz += 2) {
                int gx = x + dx;
                int gz = z + dz;
                if (!level.isLoaded(new BlockPos(gx, level.getMinBuildHeight(), gz))) {
                    return false;
                }
                if (!Terrain.buildable(level.getBlockState(new BlockPos(gx, Terrain.groundY(level, gx, gz), gz)))) {
                    return false;
                }
            }
        }
        if (!SiteFinder.flatWithin(Settings.levelTerrain ? SiteFinder.MAX_LEVELLED : SiteFinder.MAX_SLOPE, hs)) {
            return false;
        }
        if (!roofFree(level, x, z, w, d, hs)) {
            return false;
        }
        for (BuildSite other : reg.buildSitesOf(village)) {
            Blueprint ob = Blueprints.get(other.blueprint);
            if (ob != null && SiteFinder.overlaps(x, z, w, d, other.origin.getX(), other.origin.getZ(), ob.width(), ob.depth())) {
                return false;
            }
        }
        return true;
    }
}
