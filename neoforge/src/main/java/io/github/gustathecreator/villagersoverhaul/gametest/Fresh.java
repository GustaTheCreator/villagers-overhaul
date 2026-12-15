package io.github.gustathecreator.villagersoverhaul.gametest;

import io.github.gustathecreator.villagersoverhaul.village.VillageRegistry;
import net.minecraft.gametest.framework.GameTestHelper;

/** All test structures lie inside one village radius: every test starts from an empty registry. */
final class Fresh {
    private Fresh() {}

    static void registry(GameTestHelper h) {
        var level = h.getLevel();
        VillageRegistry.get(level).reset();
        // beds that earlier tests removed can leave their POI behind and attract this test's villagers
        var poi = level.getPoiManager();
        var centre = h.absolutePos(new net.minecraft.core.BlockPos(2, 2, 2));
        poi.getInRange(t -> t.is(net.minecraft.world.entity.ai.village.poi.PoiTypes.HOME), centre, 128, net.minecraft.world.entity.ai.village.poi.PoiManager.Occupancy.ANY)
                .map(r -> r.getPos())
                .filter(p -> !level.getBlockState(p).is(net.minecraft.tags.BlockTags.BEDS))
                .toList()
                .forEach(poi::remove);
    }
}
