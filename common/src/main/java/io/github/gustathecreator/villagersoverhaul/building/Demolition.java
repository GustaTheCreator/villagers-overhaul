package io.github.gustathecreator.villagersoverhaul.building;

import io.github.gustathecreator.villagersoverhaul.village.Village;
import io.github.gustathecreator.villagersoverhaul.village.VillageRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;

/** Takes a building down block by block and gives back to the village stock exactly the items its construction paid. */
public final class Demolition {
    private Demolition() {}

    /** Nearest site (under way or finished) of the village to {@code at}, or null. */
    public static BuildSite nearest(VillageRegistry reg, Village village, BlockPos at) {
        BuildSite best = null;
        double bestD = Double.MAX_VALUE;
        var all = new java.util.ArrayList<>(reg.buildSitesOf(village));
        all.addAll(reg.finishedOf(village));
        for (BuildSite s : all) {
            double d = s.origin.distSqr(at);
            if (d < bestD) {
                best = s;
                bestD = d;
            }
        }
        return best;
    }

    /**
     * Removes every block the site placed that is still there (same block type), refunds the items it paid
     * and forgets the site. Returns the number of items refunded.
     */
    public static int demolish(ServerLevel level, VillageRegistry reg, Village village, BuildSite site) {
        Blueprint bp = Blueprints.get(site.blueprint);
        int refunded = 0;
        if (bp != null) {
            int upTo = Math.min(site.progress, bp.steps().size());
            for (int i = 0; i < upTo; i++) {
                var step = bp.steps().get(i);
                var state = Construction.stateOf(level, site, step);
                BlockPos pos = Construction.posOf(site, bp, i);
                if (state.isAir() || !level.isLoaded(pos) || !level.getBlockState(pos).is(state.getBlock())) {
                    continue;
                }
                level.setBlock(pos, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 18);
                if (site.paid.get(i)) {
                    reg.stockOf(village).add(BuiltInRegistries.ITEM.getKey(state.getBlock().asItem()).toString(), 1);
                    refunded++;
                }
            }
        }
        if (reg.finishedOf(village).remove(site)) {
            reg.removeBuilt(village, site.blueprint);
        }
        reg.buildSitesOf(village).remove(site);
        reg.setDirty();
        return refunded;
    }
}
