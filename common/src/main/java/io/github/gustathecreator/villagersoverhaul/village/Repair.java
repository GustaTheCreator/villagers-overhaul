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

    /** Visible sign of a block put back by villagers: green sparkles, and the block's place sound for every fourth one. */
    public static void effect(ServerLevel level, BlockPos pos, BlockState state, int index) {
        level.sendParticles(net.minecraft.core.particles.ParticleTypes.HAPPY_VILLAGER, pos.getX() + 0.5, pos.getY() + 0.6, pos.getZ() + 0.5, 3, 0.3, 0.3, 0.3, 0);
        if (index % 4 == 0) {
            var sound = state.getSoundType().getPlaceSound();
            level.playSound(null, pos, sound, net.minecraft.sounds.SoundSource.BLOCKS, 0.8f, 1.0f);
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
            } else if (io.github.gustathecreator.villagersoverhaul.building.Construction.free(want)
                    || BoardStock.take(level, reg, village, BuiltInRegistries.ITEM.getKey(want.getBlock().asItem()).toString(), 1)) { // second halves of beds and doors cost nothing
                boolean twoPart = want.hasProperty(net.minecraft.world.level.block.state.properties.BlockStateProperties.DOUBLE_BLOCK_HALF) || want.hasProperty(net.minecraft.world.level.block.state.properties.BlockStateProperties.BED_PART);
                level.setBlock(pos, want, twoPart ? 18 : 3);
                effect(level, pos, want, done);
                log.forget(pos);
                reg.setDirty();
                done++;
            }
        }
        return done;
    }
}
