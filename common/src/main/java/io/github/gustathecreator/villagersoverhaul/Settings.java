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
    public static volatile int growthDays = 3;

    /** Add farm output for days a village spent unloaded. */
    public static volatile boolean catchUp = true;

    private Settings() {}
}
