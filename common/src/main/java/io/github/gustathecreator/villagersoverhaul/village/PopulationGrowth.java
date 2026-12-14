package io.github.gustathecreator.villagersoverhaul.village;

import io.github.gustathecreator.villagersoverhaul.Settings;
import io.github.gustathecreator.villagersoverhaul.routine.DailyRoutine;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.npc.Villager;

/**
 * A village with a spare bed and enough food gains one baby villager every {@code growthDays} Minecraft days.
 * Checked at most once per day per village, so it costs next to nothing.
 */
public final class PopulationGrowth {
    private PopulationGrowth() {}

    /** Pure rule: grow when the interval has passed, a bed is free, nobody is short of anything and at least two live there. */
    public static boolean shouldGrow(VillageStats stats, int food, long day, long lastGrowthDay, int intervalDays) {
        return intervalDays > 0
                && day - lastGrowthDay >= intervalDays
                && stats.population() >= 2
                && stats.spareBeds() > 0
                && food >= stats.population() * VillageNeeds.FOOD_PER_VILLAGER;
    }

    public static void tick(ServerLevel level, VillageRegistry reg, Village village) {
        if (Settings.growthDays <= 0) {
            return;
        }
        long day = Math.floorDiv(level.getDayTime(), (long) DailyRoutine.DAY_LENGTH);
        if (!reg.dueForGrowthCheck(village, day)) {
            return;
        }
        VillageStats stats = VillageStats.compute(level, village);
        int food = VillageNeeds.food(io.github.gustathecreator.villagersoverhaul.board.BoardStock.view(level, reg, village));
        if (!shouldGrow(stats, food, day, reg.lastGrowth(village, day), Settings.growthDays)) {
            return;
        }
        var beds = reg.freeBeds(level, village.center(), VillageRegistry.VILLAGE_RADIUS);
        if (beds.isEmpty()) {
            return;
        }
        Villager baby = EntityType.VILLAGER.spawn(level, beds.get(0).above(), MobSpawnType.BREEDING);
        if (baby != null) {
            baby.setAge(-24000);
            reg.setLastGrowth(village, day);
        }
    }
}
