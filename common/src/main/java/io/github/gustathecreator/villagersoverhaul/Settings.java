package io.github.gustathecreator.villagersoverhaul;

/** Runtime settings shared by all loaders; each loader fills these from its own config system. */
public final class Settings {
    public static volatile boolean workTasks = true;

    private Settings() {}
}
