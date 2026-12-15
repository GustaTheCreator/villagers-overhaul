package io.github.gustathecreator.villagersoverhaul.village;

import io.github.gustathecreator.villagersoverhaul.routine.DailyRoutine;
import net.minecraft.server.level.ServerLevel;

/** The once-per-Minecraft-day work of a village: catch-up for missed days, then population growth, then repair. */
public final class VillageDaily {
    private VillageDaily() {}

    public static void tick(ServerLevel level, VillageRegistry reg, Village village) {
        long day = Math.floorDiv(level.getDayTime(), (long) DailyRoutine.DAY_LENGTH);
        if (!reg.dueForDailyCheck(village, day)) {
            return;
        }
        CatchUp.apply(level, reg, village, day);
        PopulationGrowth.tick(level, reg, village, day);
        Repair.tick(level, reg, village);
        Renovate.tick(level, reg, village);
        io.github.gustathecreator.villagersoverhaul.building.AutoBuild.tick(level, reg, village);
        io.github.gustathecreator.villagersoverhaul.building.Builders.daily(level, reg, village);
        io.github.gustathecreator.villagersoverhaul.building.Obsolete.tick(reg, village);
        Starvation.tick(level, reg, village);
        Ageing.tick(level, reg, village, day);
    }
}
