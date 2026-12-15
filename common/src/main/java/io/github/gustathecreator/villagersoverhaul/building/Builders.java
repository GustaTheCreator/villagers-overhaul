package io.github.gustathecreator.villagersoverhaul.building;

import io.github.gustathecreator.villagersoverhaul.Settings;
import io.github.gustathecreator.villagersoverhaul.routine.DailyRoutine;
import io.github.gustathecreator.villagersoverhaul.village.Village;
import io.github.gustathecreator.villagersoverhaul.village.VillageRegistry;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.behavior.BlockPosTracker;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.phys.AABB;

/**
 * Walking builders. Once a day the village picks the adult villager closest to its next build site; that villager
 * walks there during working hours and places one block every few ticks (same stock rules as {@link Construction}),
 * up to the day's budget. If it cannot get there in time the day's blocks are placed at once, so a village never stalls.
 * Jobs live in memory only: a new day makes a new job.
 */
public final class Builders {
    private static final int INTERVAL = 8;
    private static final double REACH_SQ = 36;
    private static final int PATIENCE = 1200; // ticks of walking before the day's blocks are placed at once
    private static final Map<UUID, Job> JOBS = new HashMap<>();

    private static final class Job {
        final Village village;
        final BuildSite site;
        int budget = Settings.buildPerDay;
        int waited;
        int placed;

        Job(Village village, BuildSite site) {
            this.village = village;
            this.site = site;
        }
    }

    private Builders() {}

    /** Daily entry point: with walking builders on, hands the day's budget to a villager; otherwise builds at once. */
    public static void daily(ServerLevel level, VillageRegistry reg, Village village) {
        if (!Settings.walkingBuilders) {
            Construction.tick(level, reg, village);
            return;
        }
        JOBS.values().removeIf(j -> j.village.equals(village));
        var sites = reg.buildSitesOf(village);
        if (sites.isEmpty() || Settings.buildPerDay <= 0) {
            return;
        }
        BuildSite site = Priority.order(level, reg, village).get(0);
        BlockPos at = Construction.nextPos(site);
        if (at == null) {
            Construction.tick(level, reg, village); // finish a complete site, drop an unknown blueprint
            return;
        }
        int r = VillageRegistry.VILLAGE_RADIUS;
        var builders = level.getEntitiesOfClass(Villager.class, new AABB(village.center()).inflate(r, level.getHeight(), r),
                v -> !v.isBaby() && !v.isRemoved() && reg.villageAt(v.blockPosition(), r) == village);
        Villager best = null;
        for (Villager v : builders) {
            if (best == null || v.distanceToSqr(at.getCenter()) < best.distanceToSqr(at.getCenter())) {
                best = v;
            }
        }
        if (best != null) {
            JOBS.put(best.getUUID(), new Job(village, site));
        }
    }

    /** Called from the villager's AI tick. Cheap when there are no jobs. */
    public static void update(Villager v) {
        if (JOBS.isEmpty() || !(v.level() instanceof ServerLevel level) || (v.tickCount + v.getUUID().hashCode()) % INTERVAL != 0) {
            return;
        }
        Job job = JOBS.get(v.getUUID());
        if (job == null) {
            return;
        }
        var reg = VillageRegistry.get(level);
        BlockPos at = Construction.nextPos(job.site);
        if (v.isRemoved() || job.budget <= 0 || at == null || !reg.buildSitesOf(job.village).contains(job.site)) {
            end(reg, v, job);
            return;
        }
        if (v.isSleeping() || DailyRoutine.at(level.getDayTime()) != DailyRoutine.WORK) {
            return; // builds in working hours only
        }
        if (v.distanceToSqr(at.getCenter()) > REACH_SQ) {
            job.waited += INTERVAL;
            if (job.waited >= PATIENCE) {
                Construction.tick(level, reg, job.village); // could not get there: do the day's work from afar
                JOBS.remove(v.getUUID());
            } else if (job.waited % (INTERVAL * 5) == 0 || job.waited == INTERVAL) {
                v.getBrain().setMemory(MemoryModuleType.WALK_TARGET, new WalkTarget(at, 0.6f, 3));
            }
            return;
        }
        Blueprint bp = Blueprints.get(job.site.blueprint);
        v.getBrain().setMemory(MemoryModuleType.LOOK_TARGET, new BlockPosTracker(at));
        var result = Construction.place(level, reg, job.village, job.site, bp, job.placed);
        if (result == Construction.Step.PLACED) {
            v.swing(InteractionHand.MAIN_HAND);
            job.budget--;
            job.placed++;
            reg.setDirty();
        }
        if (result == Construction.Step.BLOCKED || job.site.progress >= bp.steps().size()) {
            end(reg, v, job);
        }
    }

    private static void end(VillageRegistry reg, Villager v, Job job) {
        JOBS.remove(v.getUUID());
        Construction.finish(reg, job.village, job.site);
    }
}
