package io.github.gustathecreator.villagersoverhaul.village;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.npc.Villager;

/** A player hurting or killing a villager inside a village costs that village's reputation. Shared by all loaders. */
public final class Harm {
    private Harm() {}

    public static void apply(LivingEntity victim, Entity attacker, int points) {
        if (victim instanceof Villager && attacker instanceof ServerPlayer && victim.level() instanceof ServerLevel level) {
            var reg = VillageRegistry.get(level);
            var village = reg.villageAt(victim.blockPosition(), VillageRegistry.VILLAGE_RADIUS);
            if (village != null) {
                reg.addPenalty(village, points);
            }
        }
    }
}
