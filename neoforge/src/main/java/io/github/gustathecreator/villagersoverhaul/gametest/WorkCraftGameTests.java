package io.github.gustathecreator.villagersoverhaul.gametest;

import io.github.gustathecreator.villagersoverhaul.Constants;
import io.github.gustathecreator.villagersoverhaul.work.WorkTasks;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public class WorkCraftGameTests {
    /** Every vanilla profession except none and nitwit has a visible work craft. */
    @GameTest(template = "empty", batch = "craft1", timeoutTicks = 20)
    public static void everyVanillaProfessionHasAWorkCraft(GameTestHelper h) {
        for (var prof : BuiltInRegistries.VILLAGER_PROFESSION) {
            var id = BuiltInRegistries.VILLAGER_PROFESSION.getKey(prof);
            if (!"minecraft".equals(id.getNamespace()) || prof == VillagerProfession.NONE || prof == VillagerProfession.NITWIT) {
                continue;
            }
            h.assertTrue(WorkTasks.toolFor(prof) != null, "no work craft for " + id);
        }
        h.succeed();
    }
}
