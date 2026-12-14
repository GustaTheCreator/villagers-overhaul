package io.github.gustathecreator.villagersoverhaul.village;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.phys.AABB;

/** Snapshot of a village: villagers, beds, and who has one. Source for the Town Hall board. */
public record VillageStats(int population, int beds, int homed) {
    public int homeless() {
        return Math.max(0, population - homed);
    }

    public int spareBeds() {
        return Math.max(0, beds - homed);
    }

    /** Beds missing for everyone to be housed. */
    public int bedShortage() {
        return Math.max(0, population - beds);
    }

    public List<String> lines() {
        var out = new java.util.ArrayList<String>();
        out.add("Population: " + population);
        out.add("Beds: " + beds + " (" + spareBeds() + " spare)");
        out.add("Homeless: " + homeless());
        if (bedShortage() > 0) {
            out.add("Needs: " + bedShortage() + " more bed" + (bedShortage() == 1 ? "" : "s"));
        }
        return out;
    }

    public static VillageStats compute(ServerLevel level, Village village) {
        BlockPos c = village.center();
        int r = VillageRegistry.VILLAGE_RADIUS;
        List<Villager> villagers = level.getEntitiesOfClass(Villager.class, new AABB(c).inflate(r, level.getHeight(), r),
                v -> !v.isRemoved() && VillageRegistry.get(level).villageAt(v.blockPosition(), r) == village);
        int beds = (int) level.getPoiManager()
                .getInRange(h -> h.is(PoiTypes.HOME), c, r, PoiManager.Occupancy.ANY).count();
        var reg = VillageRegistry.get(level);
        int homed = (int) villagers.stream().filter(v -> !reg.beds.ownedBy(v.getUUID()).isEmpty()).count();
        return new VillageStats(villagers.size(), beds, homed);
    }
}
