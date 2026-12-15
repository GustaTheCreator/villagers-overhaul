package io.github.gustathecreator.villagersoverhaul.village;

import io.github.gustathecreator.villagersoverhaul.Settings;
import io.github.gustathecreator.villagersoverhaul.board.BoardStock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;

/** Rebuilds logged damage a few blocks per day, paying one item per block from the village stock. */
public final class Repair {
    private Repair() {}

    /** Logs blocks about to be destroyed (explosion, fire, mob griefing) when they lie inside a known village. */
    public static void record(ServerLevel level, java.util.Collection<BlockPos> blocks) {
        if (Settings.repairPerDay <= 0 || blocks.isEmpty()) {
            return;
        }
        VillageRegistry reg = VillageRegistry.get(level);
        for (BlockPos pos : blocks) {
            Village v = reg.villageAt(pos, VillageRegistry.VILLAGE_RADIUS);
            if (v != null) {
                reg.damageOf(v).record(pos, level.getBlockState(pos));
                reg.setDirty();
            }
        }
    }

    /** Returns how many blocks were rebuilt. */
    public static int tick(ServerLevel level, VillageRegistry reg, Village village) {
        int budget = Settings.repairPerDay;
        DamageLog log = reg.damageOf(village);
        if (budget <= 0 || log.size() == 0) {
            return 0;
        }
        int done = 0;
        for (BlockPos pos : log.lowestFirst()) {
            if (done >= budget) {
                break;
            }
            if (!level.isLoaded(pos)) {
                continue;
            }
            BlockState want = log.stateAt(pos);
            BlockState now = level.getBlockState(pos);
            if (now.is(want.getBlock())) { // already back (or rebuilt by someone)
                log.forget(pos);
                reg.setDirty();
            } else if (!now.isAir() && !now.canBeReplaced()) { // something else stands there now: give up on this spot
                log.forget(pos);
                reg.setDirty();
            } else if (BoardStock.take(level, reg, village, BuiltInRegistries.ITEM.getKey(want.getBlock().asItem()).toString(), 1)) {
                level.setBlockAndUpdate(pos, want);
                log.forget(pos);
                reg.setDirty();
                done++;
            }
        }
        return done;
    }
}
