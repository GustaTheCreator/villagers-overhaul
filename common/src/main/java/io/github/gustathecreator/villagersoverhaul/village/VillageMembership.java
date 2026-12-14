package io.github.gustathecreator.villagersoverhaul.village;

import io.github.gustathecreator.villagersoverhaul.identity.VillagerNaming;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.npc.Villager;

/** Makes sure the village a villager lives in exists (and has a name), and that villager names stay unique. Membership itself is positional. */
public final class VillageMembership {
    private static final int INTERVAL = 200;

    private VillageMembership() {}

    public static void update(Villager v) {
        if (v.level() instanceof ServerLevel level && (v.tickCount == 20 || (v.tickCount + v.getUUID().hashCode()) % INTERVAL == 0)) {
            var reg = VillageRegistry.get(level);
            PopulationGrowth.tick(level, reg, reg.villageFor(level, v.blockPosition()));
            VillagerNaming.fixDuplicate(v);
        }
    }
}
