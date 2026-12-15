package io.github.gustathecreator.villagersoverhaul;

import net.neoforged.fml.ModContainer;
import net.neoforged.fml.config.ModConfig.Type;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.ModConfigSpec;

final class ModConfig {
    private static final ModConfigSpec.Builder B = new ModConfigSpec.Builder();
    private static final ModConfigSpec.BooleanValue WORK_TASKS =
            B.comment("Villagers hold tools and show work effects at their job site").define("workTasks", true);
    private static final ModConfigSpec.BooleanValue ROUTINE_TASKS =
            B.comment("Villagers eat at breakfast and dinner and chat while the village socialises").define("routineTasks", true);
    private static final ModConfigSpec.BooleanValue ANNOUNCE_VILLAGE =
            B.comment("Show the village name as a title when a player enters a village").define("announceVillage", true);
    private static final ModConfigSpec.IntValue DAYS_PER_WEEK =
            B.comment("Minecraft days in a calendar week").defineInRange("daysPerWeek", 7, 1, 100);
    private static final ModConfigSpec.IntValue DAYS_PER_MONTH =
            B.comment("Minecraft days in a calendar month").defineInRange("daysPerMonth", 28, 1, 1000);
    private static final ModConfigSpec.IntValue MONTHS_PER_YEAR =
            B.comment("Months in a calendar year").defineInRange("monthsPerYear", 12, 1, 100);
    private static final ModConfigSpec.IntValue GROWTH_DAYS =
            B.comment("Minecraft days between new villagers in a village with a spare bed and enough food (0 = off)").defineInRange("growthDays", 5, 0, 1000);
    private static final ModConfigSpec.BooleanValue CATCH_UP =
            B.comment("Add farm output to the village stock for days the village was unloaded").define("catchUp", true);
    private static final ModConfigSpec.IntValue REPAIR_PER_DAY =
            B.comment("Blocks of explosion damage rebuilt per village per Minecraft day, paid from the village stock (0 = off)").defineInRange("repairPerDay", 32, 0, 10000);
    private static final ModConfigSpec.BooleanValue REST_DAYS =
            B.comment("The last day of each calendar week is a rest day: villagers do not work and gather instead").define("restDays", true);
    private static final ModConfigSpec.IntValue STARVE_DAYS =
            B.comment("Days in a row without food before a village with a Town Hall board loses a villager (0 = off)").defineInRange("starveDays", 5, 0, 1000);
    private static final ModConfigSpec.IntValue BUILD_PER_DAY =
            B.comment("Blocks a village places per Minecraft day on its build sites, paid from its stock (0 = off)").defineInRange("buildPerDay", 64, 0, 100000);
    private static final ModConfigSpec.BooleanValue WALKING_BUILDERS =
            B.comment("A villager walks to the build site and places the day's blocks one by one (false = placed at once)").define("walkingBuilders", true);
    private static final ModConfigSpec.BooleanValue AUTO_BUILD =
            B.comment("A village short of beds, with a Town Hall board and enough stock, starts a hut by itself").define("autoBuild", true);
    private static final ModConfigSpec.IntValue LIFESPAN_DAYS =
            B.comment("Minecraft days an adult villager lives before dying of old age, counted from when the mod first saw it (0 = never)").defineInRange("lifespanDays", 0, 0, 1000000);
    private static final ModConfigSpec SPEC = B.build();

    private ModConfig() {}

    static void register(IEventBus bus, ModContainer container) {
        container.registerConfig(Type.COMMON, SPEC);
        bus.addListener((ModConfigEvent e) -> {
            if (e.getConfig().getSpec() == SPEC) {
                Settings.workTasks = WORK_TASKS.get();
                Settings.routineTasks = ROUTINE_TASKS.get();
                Settings.announceVillage = ANNOUNCE_VILLAGE.get();
                Settings.catchUp = CATCH_UP.get();
                Settings.restDays = REST_DAYS.get();
                Settings.buildPerDay = BUILD_PER_DAY.get();
                Settings.walkingBuilders = WALKING_BUILDERS.get();
                Settings.autoBuild = AUTO_BUILD.get();
                Settings.lifespanDays = LIFESPAN_DAYS.get();
                Settings.starveDays = STARVE_DAYS.get();
                Settings.growthDays = GROWTH_DAYS.get();
                Settings.repairPerDay = REPAIR_PER_DAY.get();
                Settings.daysPerWeek = DAYS_PER_WEEK.get();
                Settings.daysPerMonth = DAYS_PER_MONTH.get();
                Settings.monthsPerYear = MONTHS_PER_YEAR.get();
            }
        });
    }
}
