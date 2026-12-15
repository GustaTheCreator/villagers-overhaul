package io.github.gustathecreator.villagersoverhaul.village;

import io.github.gustathecreator.villagersoverhaul.Settings;
import io.github.gustathecreator.villagersoverhaul.board.BoardStock;
import io.github.gustathecreator.villagersoverhaul.building.BiomeStyle;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.level.block.state.BlockState;

/** The daily world step of renovation: applies the cells {@link Renovation#holes} finds. */
public final class Renovate {
    private Renovate() {}

    /** Once a day: fills missing walls and roofs of houses with a bed, paying planks from the stock. Returns blocks placed. */
    public static int tick(ServerLevel level, VillageRegistry reg, Village village) {
        if (!Settings.renovate) {
            return 0;
        }
        int budget = Math.max(8, Settings.repairPerDay / 2);
        BlockPos c = village.center();
        List<BlockPos> beds = level.getPoiManager().getInRange(h -> h.is(PoiTypes.HOME), c, VillageRegistry.VILLAGE_RADIUS, PoiManager.Occupancy.ANY)
                .map(r -> r.getPos()).sorted(java.util.Comparator.comparingLong(BlockPos::asLong)).toList();
        var sites = reg.buildSitesOf(village);
        int done = 0;
        for (BlockPos bed : beds) {
            if (done >= budget) {
                break;
            }
            if (!level.isLoaded(bed) || sites.stream().anyMatch(st -> st.origin.distManhattan(bed) < 24)) {
                continue;
            }
            Renovation.Solid solid = (x, y, z) -> level.getBlockState(new BlockPos(x, y, z)).blocksMotion();
            List<int[]> cells = Renovation.holes(solid, bed.getX(), bed.getY(), bed.getZ());
            String style = level.getBiome(bed).unwrapKey().map(k -> k.location().getPath()).orElse("plains");
            String planks = BiomeStyle.substitute(style, "minecraft:oak_planks");
            BlockState state = net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse(planks)).defaultBlockState();
            for (int[] cell : cells) {
                if (done >= budget) {
                    break;
                }
                BlockPos pos = new BlockPos(cell[0], cell[1], cell[2]);
                if (!level.isLoaded(pos) || !(level.getBlockState(pos).isAir() || level.getBlockState(pos).canBeReplaced())) {
                    continue;
                }
                if (!BoardStock.take(level, reg, village, planks, 1)) {
                    return done; // out of planks: wait for the stock
                }
                level.setBlock(pos, state, 3);
                Repair.effect(level, pos, state, done);
                done++;
            }
        }
        return done;
    }
}
