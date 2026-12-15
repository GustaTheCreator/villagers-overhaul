package io.github.gustathecreator.villagersoverhaul.building;

import io.github.gustathecreator.villagersoverhaul.Settings;
import io.github.gustathecreator.villagersoverhaul.board.BoardStock;
import io.github.gustathecreator.villagersoverhaul.village.Village;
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

    private AutoBuild() {}

    /** Returns the new site, or null when nothing was started. */
    public static BuildSite tick(ServerLevel level, VillageRegistry reg, Village village) {
        return tick(level, reg, village, null);
    }

    /** As {@link #tick(ServerLevel, VillageRegistry, Village)} with given stats (null = measure them); lets tests fix the shortage. */
    public static BuildSite tick(ServerLevel level, VillageRegistry reg, Village village, VillageStats stats) {
        if (!Settings.autoBuild || !reg.buildSitesOf(village).isEmpty()) {
            return null;
        }
        BlockPos board = reg.boardOf(village);
        Blueprint bp = Blueprints.get(HOUSE);
        if (board == null || bp == null || !level.isLoaded(board) || (stats != null ? stats : VillageStats.compute(level, village)).bedShortage() <= 0) {
            return null;
        }
        var stock = BoardStock.view(level, reg, village);
        BlockPos c = village.center();
        for (int[] at : SiteFinder.candidates(c.getX(), c.getZ())) {
            if (fits(level, reg, village, bp, at[0], at[1])) {
                String style = Construction.styleAt(level, bp, at[0], at[1]);
                for (var need : bp.cost().entrySet()) {
                    if (stock.count(BiomeStyle.substitute(style, need.getKey())) < need.getValue()) {
                        return null; // flat spot found but not enough material: wait
                    }
                }
                return Construction.start(level, reg, HOUSE, at[0], at[1]);
            }
        }
        return null;
    }

    private static boolean fits(ServerLevel level, VillageRegistry reg, Village village, Blueprint bp, int x, int z) {
        int w = bp.width();
        int d = bp.depth();
        int[][] pts = {{x, z}, {x + w - 1, z}, {x, z + d - 1}, {x + w - 1, z + d - 1}, {x + w / 2, z + d / 2}};
        int[] hs = new int[pts.length];
        for (int i = 0; i < pts.length; i++) {
            if (!level.isLoaded(new BlockPos(pts[i][0], level.getMinBuildHeight(), pts[i][1]))) {
                return false;
            }
            int h = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pts[i][0], pts[i][1]);
            hs[i] = h;
            var ground = level.getBlockState(new BlockPos(pts[i][0], h - 1, pts[i][1]));
            if (!ground.getFluidState().isEmpty() || ground.canBeReplaced()) {
                        return false;
            }
        }
        if (!SiteFinder.flat(hs)) {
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
