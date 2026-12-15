package io.github.gustathecreator.villagersoverhaul.village;

import io.github.gustathecreator.villagersoverhaul.Settings;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.phys.AABB;

/**
 * Optional lifespan: an adult villager seen for {@code lifespanDays} Minecraft days dies of old age.
 * Off by default (0). The last two adults of a village are never taken.
 */
public final class Ageing {
    private Ageing() {}

    /** Pure: has this villager reached the limit. */
    public static boolean tooOld(long bornDay, long today, int lifespanDays) {
        return lifespanDays > 0 && today - bornDay >= lifespanDays;
    }

    /** Returns how many villagers died of old age (0 or 1 per day, to keep a village from collapsing at once). */
    public static int tick(ServerLevel level, VillageRegistry reg, Village village, long day) {
        int r = VillageRegistry.VILLAGE_RADIUS;
        var adults = level.getEntitiesOfClass(Villager.class, new AABB(village.center()).inflate(r, level.getHeight(), r),
                v -> !v.isRemoved() && !v.isBaby() && reg.villageAt(v.blockPosition(), r) == village);
        Villager oldest = null;
        long oldestBorn = Long.MAX_VALUE;
        for (Villager v : adults) {
            long b = reg.bornDay(v.getUUID(), day);
            if (b < oldestBorn) {
                oldestBorn = b;
                oldest = v;
            }
        }
        if (oldest == null || adults.size() < 3 || !tooOld(oldestBorn, day, Settings.lifespanDays)) {
            return 0;
        }
        reg.forgetBorn(oldest.getUUID());
        oldest.hurt(level.damageSources().generic(), Float.MAX_VALUE);
        return 1;
    }
}
