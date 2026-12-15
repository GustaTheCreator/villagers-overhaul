package io.github.gustathecreator.villagersoverhaul.village;

import io.github.gustathecreator.villagersoverhaul.Settings;
import io.github.gustathecreator.villagersoverhaul.board.BoardStock;
import io.github.gustathecreator.villagersoverhaul.board.TownHallBoardBlock;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.phys.AABB;

/**
 * A village with a Town Hall board that has no food for {@code starveDays} days in a row loses its
 * longest-lived adult villager, then starts counting again. Villages without a board are never touched.
 */
public final class Starvation {
    private Starvation() {}

    /** Consecutive hungry days after one more day. Pure. */
    public static int nextHungryDays(int hungryDays, boolean noFood) {
        return noFood ? hungryDays + 1 : 0;
    }

    public static boolean starves(int hungryDays, int limit) {
        return limit > 0 && hungryDays >= limit;
    }

    /** Returns true when a villager died. */
    public static boolean tick(ServerLevel level, VillageRegistry reg, Village village) {
        var board = reg.boardOf(village);
        if (Settings.starveDays <= 0 || board == null || !level.isLoaded(board) || !(level.getBlockState(board).getBlock() instanceof TownHallBoardBlock)) {
            reg.setHungryDays(village, 0);
            return false;
        }
        int hungry = nextHungryDays(reg.hungryDays(village), VillageNeeds.food(BoardStock.view(level, reg, village)) == 0);
        if (!starves(hungry, Settings.starveDays)) {
            reg.setHungryDays(village, hungry);
            return false;
        }
        reg.setHungryDays(village, 0);
        int r = VillageRegistry.VILLAGE_RADIUS;
        var adults = level.getEntitiesOfClass(Villager.class, new AABB(village.center()).inflate(r, level.getHeight(), r),
                v -> !v.isRemoved() && !v.isBaby() && reg.villageAt(v.blockPosition(), r) == village);
        if (adults.size() < 2) { // never wipe a village out
            return false;
        }
        adults.stream().max(java.util.Comparator.comparingInt((Villager v) -> v.tickCount)).ifPresent(v -> v.hurt(level.damageSources().starve(), Float.MAX_VALUE));
        return true;
    }
}
