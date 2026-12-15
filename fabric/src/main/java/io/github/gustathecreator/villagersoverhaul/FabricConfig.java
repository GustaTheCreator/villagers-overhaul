package io.github.gustathecreator.villagersoverhaul;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import net.fabricmc.loader.api.FabricLoader;

/** Reads config/villagers_overhaul.properties into {@link Settings}; writes it with defaults on first run. */
final class FabricConfig {
    private FabricConfig() {}

    static void load() {
        Path file = FabricLoader.getInstance().getConfigDir().resolve(Constants.MOD_ID + ".properties");
        Properties p = new Properties();
        if (Files.exists(file)) {
            try (var in = Files.newBufferedReader(file)) {
                p.load(in);
            } catch (IOException e) {
                Constants.LOG.error("Cannot read {}: {}", file, e.toString());
            }
        }
        Settings.workTasks = bool(p, "workTasks", Settings.workTasks);
        Settings.routineTasks = bool(p, "routineTasks", Settings.routineTasks);
        Settings.announceVillage = bool(p, "announceVillage", Settings.announceVillage);
        Settings.daysPerWeek = num(p, "daysPerWeek", Settings.daysPerWeek);
        Settings.daysPerMonth = num(p, "daysPerMonth", Settings.daysPerMonth);
        Settings.monthsPerYear = num(p, "monthsPerYear", Settings.monthsPerYear);
        Settings.growthDays = num(p, "growthDays", Settings.growthDays);
        Settings.catchUp = bool(p, "catchUp", Settings.catchUp);
        Settings.repairPerDay = num(p, "repairPerDay", Settings.repairPerDay);
        Settings.restDays = bool(p, "restDays", Settings.restDays);
        Settings.starveDays = num(p, "starveDays", Settings.starveDays);
        Settings.buildPerDay = num(p, "buildPerDay", Settings.buildPerDay);
        Settings.walkingBuilders = bool(p, "walkingBuilders", Settings.walkingBuilders);
        Settings.autoBuild = bool(p, "autoBuild", Settings.autoBuild);
        Settings.lifespanDays = num(p, "lifespanDays", Settings.lifespanDays);
        Settings.maxSites = num(p, "maxSites", Settings.maxSites);
        Settings.obsoleteDays = num(p, "obsoleteDays", Settings.obsoleteDays);
        Settings.renovate = bool(p, "renovate", Settings.renovate);
        Settings.levelTerrain = bool(p, "levelTerrain", Settings.levelTerrain);
        Settings.workParticlePercent = num(p, "workParticlePercent", Settings.workParticlePercent);
        Settings.workDisabled = str(p, "workDisabled", Settings.workDisabled);
        if (!Files.exists(file)) {
            Properties out = new Properties();
            out.setProperty("workTasks", String.valueOf(Settings.workTasks));
            out.setProperty("routineTasks", String.valueOf(Settings.routineTasks));
            out.setProperty("announceVillage", String.valueOf(Settings.announceVillage));
            out.setProperty("daysPerWeek", String.valueOf(Settings.daysPerWeek));
            out.setProperty("daysPerMonth", String.valueOf(Settings.daysPerMonth));
            out.setProperty("monthsPerYear", String.valueOf(Settings.monthsPerYear));
            out.setProperty("growthDays", String.valueOf(Settings.growthDays));
            out.setProperty("catchUp", String.valueOf(Settings.catchUp));
            out.setProperty("repairPerDay", String.valueOf(Settings.repairPerDay));
            out.setProperty("restDays", String.valueOf(Settings.restDays));
            out.setProperty("starveDays", String.valueOf(Settings.starveDays));
            out.setProperty("buildPerDay", String.valueOf(Settings.buildPerDay));
            out.setProperty("walkingBuilders", String.valueOf(Settings.walkingBuilders));
            out.setProperty("autoBuild", String.valueOf(Settings.autoBuild));
            out.setProperty("lifespanDays", String.valueOf(Settings.lifespanDays));
            out.setProperty("maxSites", String.valueOf(Settings.maxSites));
            out.setProperty("obsoleteDays", String.valueOf(Settings.obsoleteDays));
            out.setProperty("renovate", String.valueOf(Settings.renovate));
            out.setProperty("levelTerrain", String.valueOf(Settings.levelTerrain));
            out.setProperty("workParticlePercent", String.valueOf(Settings.workParticlePercent));
            out.setProperty("workDisabled", String.valueOf(Settings.workDisabled));
            try (var w = Files.newBufferedWriter(file)) {
                out.store(w, "Villagers Overhaul settings; see the README for what each does");
            } catch (IOException e) {
                Constants.LOG.error("Cannot write {}: {}", file, e.toString());
            }
        }
    }

    private static String str(Properties p, String key, String def) {
        String v = p.getProperty(key);
        return v == null ? def : v.trim();
    }

    private static boolean bool(Properties p, String key, boolean def) {
        String v = p.getProperty(key);
        return v == null ? def : Boolean.parseBoolean(v.trim());
    }

    private static int num(Properties p, String key, int def) {
        try {
            String v = p.getProperty(key);
            return v == null ? def : Math.max(0, Integer.parseInt(v.trim()));
        } catch (NumberFormatException e) {
            return def;
        }
    }
}
