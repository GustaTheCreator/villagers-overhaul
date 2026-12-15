package io.github.gustathecreator.villagersoverhaul;

/** Runtime settings shared by all loaders; each loader fills these from its own config system. */
public final class Settings {
    public static volatile boolean workTasks = true;
    public static volatile boolean routineTasks = true;
    public static volatile boolean announceVillage = true;

    public static volatile int daysPerWeek = 7;
    public static volatile int daysPerMonth = 28;
    public static volatile int monthsPerYear = 12;

    /** Minecraft days between new villagers in a village with spare beds and food; 0 turns growth off. */
    public static volatile int growthDays = 5;

    /** Add farm output for days a village spent unloaded. */
    public static volatile boolean catchUp = true;

    /** Blocks of logged explosion damage rebuilt per village per Minecraft day; 0 turns repair off. */
    public static volatile int repairPerDay = 32;

    /** The last day of each calendar week is a rest day: no work, villagers gather instead. */
    public static volatile boolean restDays = true;

    /** Days in a row without food before a village with a board loses a villager; 0 turns it off. */
    public static volatile int starveDays = 5;

    /** Blocks a village places per Minecraft day on its build sites; 0 turns building off. */
    public static volatile int buildPerDay = 64;
    public static volatile boolean walkingBuilders = true;
    public static volatile boolean autoBuild = true;
    public static volatile int lifespanDays = 0;

    /** Build sites a village starts by itself at the same time (manual /villagers build ignores it) */
    public static volatile int maxSites = 1;

    /** Days a finished hut stays with nobody sleeping in it before it counts as obsolete (0 = never) */
    public static volatile int obsoleteDays = 7;

    /** Villagers renovate run-down vanilla houses (missing walls or roof) from the village stock */
    public static volatile boolean renovate = true;

    /** Cut and fill uneven ground under a new building (paid from stock) instead of rejecting slopes */
    public static volatile boolean levelTerrain = true;

    /** Percentage of the work particles shown (0 = no particles, sounds stay) */
    public static volatile int workParticlePercent = 100;

    /** Comma separated professions without work effects, e.g. butcher,mason */
    public static volatile String workDisabled = "";

    private Settings() {}
}
