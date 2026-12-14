package io.github.gustathecreator.villagersoverhaul.routine;

import io.github.gustathecreator.villagersoverhaul.Settings;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.schedule.Activity;
import net.minecraft.world.entity.schedule.Schedule;
import net.minecraft.world.entity.schedule.ScheduleBuilder;

/**
 * The last day of each calendar week is a rest day: adults skip work and spend the day idling and
 * gathering. Done by swapping the brain's schedule, so no villager is touched on other days.
 */
public final class RestDay {
    private static final int INTERVAL = 100;
    // not registered: a Schedule is only a timeline lookup, and the registry is frozen by now
    private static final Schedule REST = new ScheduleBuilder(new Schedule())
            .changeActivityAt(10, Activity.IDLE)
            .changeActivityAt(DailyRoutine.REST_GATHER_FROM, Activity.MEET)
            .changeActivityAt(DailyRoutine.REST_GATHER_TO, Activity.IDLE)
            .changeActivityAt(12000, Activity.REST)
            .build();

    private RestDay() {}

    public static void update(Villager v) {
        if (!(v.level() instanceof ServerLevel level) || v.isBaby() || (v.tickCount + v.getUUID().hashCode()) % INTERVAL != 0) {
            return;
        }
        Brain<Villager> brain = v.getBrain();
        boolean rest = Settings.restDays && DailyRoutine.isRestDay(level.getDayTime(), Settings.daysPerWeek);
        if (rest && brain.getSchedule() != REST) {
            brain.setSchedule(REST);
        } else if (!rest && brain.getSchedule() == REST) {
            brain.setSchedule(Schedule.VILLAGER_DEFAULT);
        }
    }
}
