package io.github.gustathecreator.villagersoverhaul.village;

import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.npc.Villager;

/**
 * One villager per workstation. Vanilla acquires JOB_SITE itself; we only adopt it, and drop it when
 * another villager owns the block, the block is gone, or it no longer fits the profession.
 */
public final class SiteAssigner {
    private static final int CHECK_INTERVAL = 40;

    private SiteAssigner() {}

    public static void update(Villager v) {
        if (!(v.level() instanceof ServerLevel level) || (v.tickCount + v.getUUID().hashCode() + 13) % CHECK_INTERVAL != 0) {
            return;
        }
        VillageRegistry reg = VillageRegistry.get(level);
        UUID id = v.getUUID();
        var brain = v.getBrain();

        for (long p : reg.sites.ownedBy(id)) { // stale claims: block gone or wrong for the profession
            if (!fits(v, level, BlockPos.of(p))) {
                reg.sites.release(p);
                reg.setDirty();
            }
        }

        var site = brain.getMemory(MemoryModuleType.JOB_SITE);
        if (site.isEmpty()) {
            return;
        }
        BlockPos pos = site.get().pos();
        if (site.get().dimension() != level.dimension() || !fits(v, level, pos)) {
            brain.eraseMemory(MemoryModuleType.JOB_SITE);
            return;
        }
        UUID owner = reg.sites.ownerOf(pos.asLong());
        if (owner == null) {
            reg.sites.claim(pos.asLong(), id);
            reg.setDirty();
        } else if (!owner.equals(id)) {
            brain.eraseMemory(MemoryModuleType.JOB_SITE); // someone else works here; do not touch their ticket
        }
    }

    private static boolean fits(Villager v, ServerLevel level, BlockPos pos) {
        return level.getPoiManager().getType(pos).filter(t -> v.getVillagerData().getProfession().heldJobSite().test(t)).isPresent();
    }
}
