package io.github.gustathecreator.villagersoverhaul.village;

import io.github.gustathecreator.villagersoverhaul.Settings;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.phys.AABB;

/**
 * Catch-up for days a village was unloaded: nothing was simulated, so on the next daily check we add what
 * its farmers would have produced. Cheap on purpose: one count and one addition, no pathfinding.
 */
public final class CatchUp {
    public static final int MAX_DAYS = 10;
    public static final int FOOD_PER_FARMER_PER_DAY = 8;

    private CatchUp() {}

    /** Whole days nobody saw the village (today and the last seen day excluded), capped. Pure. */
    public static int missedDays(long today, long lastSeen) {
        return (int) Math.max(0, Math.min(MAX_DAYS, today - lastSeen - 1));
    }

    public static int farmFood(int farmers, int days) {
        return farmers * days * FOOD_PER_FARMER_PER_DAY;
    }

    public static void apply(ServerLevel level, VillageRegistry reg, Village village, long day) {
        int missed = missedDays(day, reg.lastSeen(village, day));
        reg.setLastSeen(village, day);
        if (missed == 0 || !Settings.catchUp) {
            return;
        }
        int r = VillageRegistry.VILLAGE_RADIUS;
        int farmers = level.getEntitiesOfClass(Villager.class, new AABB(village.center()).inflate(r, level.getHeight(), r),
                v -> v.getVillagerData().getProfession() == VillagerProfession.FARMER && reg.villageAt(v.blockPosition(), r) == village).size();
        int food = farmFood(farmers, missed);
        if (food > 0) {
            reg.stockOf(village).add("minecraft:bread", food);
        }
    }
}
