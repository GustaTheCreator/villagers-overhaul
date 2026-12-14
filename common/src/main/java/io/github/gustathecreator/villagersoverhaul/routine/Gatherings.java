package io.github.gustathecreator.villagersoverhaul.routine;

import io.github.gustathecreator.villagersoverhaul.Settings;
import io.github.gustathecreator.villagersoverhaul.location.Destinations;
import io.github.gustathecreator.villagersoverhaul.location.Location;
import io.github.gustathecreator.villagersoverhaul.village.VillageRegistry;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.entity.npc.Villager;

/**
 * Sends the socialising villagers to a marked location (market, park, ...) instead of the bell, by
 * owning their MEETING_POINT memory; vanilla's MEET activity then walks there. Outside the socialise
 * phase our memory is dropped so vanilla finds the bell again. Same trick as the bed (see docs/villager-ai-hooks.md).
 */
public final class Gatherings {
    private static final int INTERVAL = 40;

    private Gatherings() {}

    public static void update(Villager v) {
        if (!Settings.routineTasks || !(v.level() instanceof ServerLevel level) || v.isBaby()) {
            return;
        }
        var brain = v.getBrain();
        Optional<GlobalPos> current = brain.getMemory(MemoryModuleType.MEETING_POINT);
        boolean turn = (v.tickCount + v.getUUID().hashCode()) % INTERVAL == 0;
        // vanilla's ValidateNearbyPoi erases a non-bell meeting point once the villager is within 16 blocks of it,
        // so while socialising we restore it on the very tick it goes missing
        if (current.isPresent() && !turn) {
            return;
        }
        boolean ours = current.isPresent() && !level.getPoiManager().existsAtPosition(PoiTypes.MEETING, current.get().pos());
        boolean gather = DailyRoutine.at(level.getDayTime()) == DailyRoutine.SOCIALISE
                || (Settings.restDays && DailyRoutine.gathering(level.getDayTime(), Settings.daysPerWeek));
        if (!gather) {
            if (ours) {
                brain.eraseMemory(MemoryModuleType.MEETING_POINT);
            }
            return;
        }
        var reg = VillageRegistry.get(level);
        if (reg.locations.isEmpty()) {
            return; // nothing marked: leave the bell to vanilla
        }
        var village = reg.villageAt(v.blockPosition(), VillageRegistry.VILLAGE_RADIUS);
        if (village == null) {
            return;
        }
        var near = reg.locations.stream()
                .filter(l -> reg.villageAt(new BlockPos(l.centerX(), l.minY(), l.centerZ()), VillageRegistry.VILLAGE_RADIUS) == village)
                .toList();
        Location pick = Destinations.pick(near, v.getUUID().hashCode() + Math.floorDiv(level.getDayTime(), (long) DailyRoutine.DAY_LENGTH));
        if (pick == null) {
            return;
        }
        GlobalPos target = GlobalPos.of(level.dimension(), new BlockPos(pick.centerX(), pick.minY(), pick.centerZ()));
        if (!current.equals(Optional.of(target))) {
            brain.setMemory(MemoryModuleType.MEETING_POINT, target);
        }
    }
}
