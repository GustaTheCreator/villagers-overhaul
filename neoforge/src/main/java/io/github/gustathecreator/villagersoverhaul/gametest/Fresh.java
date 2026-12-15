package io.github.gustathecreator.villagersoverhaul.gametest;

import io.github.gustathecreator.villagersoverhaul.village.VillageRegistry;
import net.minecraft.gametest.framework.GameTestHelper;

/** All test structures lie inside one village radius: every test starts from an empty registry. */
final class Fresh {
    private Fresh() {}

    static void registry(GameTestHelper h) {
        VillageRegistry.get(h.getLevel()).reset();
    }
}
