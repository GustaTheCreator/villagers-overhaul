package io.github.gustathecreator.villagersoverhaul.village;

import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.entity.npc.Villager;

/**
 * Keeps each villager's HOME memory in line with the registry. Vanilla only acquires a bed while HOME
 * is absent, so owning HOME ourselves is enough to stop it taking another (see docs/villager-ai-hooks.md).
 */
public final class BedAssigner {
    private static final int CHECK_INTERVAL = 40;
    private static final int SEARCH_RADIUS = 48;

    private BedAssigner() {}

    public static void update(Villager v) {
        if (!(v.level() instanceof ServerLevel level) || (v.tickCount + v.getUUID().hashCode()) % CHECK_INTERVAL != 0) {
            return;
        }
        VillageRegistry reg = VillageRegistry.get(level);
        UUID id = v.getUUID();
        var brain = v.getBrain();
        PoiManager poi = level.getPoiManager();

        Optional<GlobalPos> home = brain.getMemory(MemoryModuleType.HOME);
        if (home.isPresent() && home.get().dimension() == level.dimension()) {
            long p = home.get().pos().asLong();
            UUID owner = reg.beds.ownerOf(p);
            if (owner == null) {
                reg.beds.claim(p, id); // adopt a bed vanilla gave this villager
                reg.setDirty();
                return;
            }
            if (owner.equals(id)) {
                if (poi.existsAtPosition(PoiTypes.HOME, home.get().pos())) {
                    return;
                }
                reg.beds.release(p); // bed destroyed: drop it now, do not wait for vanilla to clear HOME
                reg.setDirty();
            }
            brain.eraseMemory(MemoryModuleType.HOME); // lost bed, or someone else owns it; do not release their ticket
        } else if (home.isPresent()) {
            brain.eraseMemory(MemoryModuleType.HOME);
        }

        for (long p : reg.beds.ownedBy(id)) {
            BlockPos pos = BlockPos.of(p);
            if (poi.existsAtPosition(PoiTypes.HOME, pos)) { // vanilla dropped HOME (player in bed...): restore it
                take(poi, pos);
                brain.setMemory(MemoryModuleType.HOME, GlobalPos.of(level.dimension(), pos));
                return;
            }
            reg.beds.release(p); // bed destroyed
            reg.setDirty();
        }

        for (BlockPos bed : reg.freeBeds(level, v.blockPosition(), SEARCH_RADIUS)) {
            if (take(poi, bed)) {
                reg.beds.claim(bed.asLong(), id);
                reg.setDirty();
                brain.setMemory(MemoryModuleType.HOME, GlobalPos.of(level.dimension(), bed));
                return;
            }
        }
    }

    public static void release(Villager v) {
        if (v.level() instanceof ServerLevel level) {
            VillageRegistry reg = VillageRegistry.get(level);
            reg.beds.releaseAll(v.getUUID());
            reg.sites.releaseAll(v.getUUID());
            reg.setDirty();
        }
    }

    private static boolean take(PoiManager poi, BlockPos bed) {
        return poi.take(h -> h.is(PoiTypes.HOME), (h, p) -> p.equals(bed), bed, 1).isPresent();
    }
}
