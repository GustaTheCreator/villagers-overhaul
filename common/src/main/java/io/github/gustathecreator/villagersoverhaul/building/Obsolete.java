package io.github.gustathecreator.villagersoverhaul.building;

import io.github.gustathecreator.villagersoverhaul.Settings;
import io.github.gustathecreator.villagersoverhaul.village.Village;
import io.github.gustathecreator.villagersoverhaul.village.VillageRegistry;

/**
 * A finished hut is obsolete when nobody has slept in it for {@code obsoleteDays} days in a row. Nothing is
 * demolished by itself: the status command lists obsolete buildings and an op demolishes them.
 */
public final class Obsolete {
    private Obsolete() {}

    /** Next counter value: reset when someone sleeps there, one more day otherwise. Pure. */
    public static int next(int emptyDays, boolean occupied) {
        return occupied ? 0 : emptyDays + 1;
    }

    /** True once the counter reaches the setting (0 = never). Pure. */
    public static boolean is(int emptyDays, int obsoleteDays) {
        return obsoleteDays > 0 && emptyDays >= obsoleteDays;
    }

    public static boolean is(BuildSite site) {
        return is(site.emptyDays, Settings.obsoleteDays);
    }

    /** Daily: count empty days of the village's finished huts. */
    public static void tick(VillageRegistry reg, Village village) {
        for (BuildSite site : reg.finishedOf(village)) {
            Blueprint bp = Blueprints.get(site.blueprint);
            if (bp == null || !site.blueprint.startsWith(AutoBuild.HOUSE)) {
                continue;
            }
            int span = Math.max(bp.width(), bp.depth());
            boolean occupied = reg.beds.entries().stream().anyMatch(e -> {
                var p = net.minecraft.core.BlockPos.of(e.getKey());
                return p.getX() >= site.origin.getX() && p.getX() < site.origin.getX() + span
                        && p.getZ() >= site.origin.getZ() && p.getZ() < site.origin.getZ() + span
                        && Math.abs(p.getY() - site.origin.getY()) <= 8;
            });
            site.emptyDays = next(site.emptyDays, occupied);
        }
        reg.setDirty();
    }
}
