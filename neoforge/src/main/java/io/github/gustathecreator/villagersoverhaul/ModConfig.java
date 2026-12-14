package io.github.gustathecreator.villagersoverhaul;

import net.neoforged.fml.ModContainer;
import net.neoforged.fml.config.ModConfig.Type;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.ModConfigSpec;

final class ModConfig {
    private static final ModConfigSpec.Builder B = new ModConfigSpec.Builder();
    private static final ModConfigSpec.BooleanValue WORK_TASKS =
            B.comment("Villagers hold tools and show work effects at their job site").define("workTasks", true);
    private static final ModConfigSpec SPEC = B.build();

    private ModConfig() {}

    static void register(IEventBus bus, ModContainer container) {
        container.registerConfig(Type.COMMON, SPEC);
        bus.addListener((ModConfigEvent e) -> {
            if (e.getConfig().getSpec() == SPEC) {
                Settings.workTasks = WORK_TASKS.get();
            }
        });
    }
}
