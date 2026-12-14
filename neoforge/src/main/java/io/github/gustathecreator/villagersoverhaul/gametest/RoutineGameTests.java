package io.github.gustathecreator.villagersoverhaul.gametest;

import io.github.gustathecreator.villagersoverhaul.Constants;
import io.github.gustathecreator.villagersoverhaul.village.VillageRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Daily routine (meals) and village naming. Each test has its own batch so they run one after another. */
@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public class RoutineGameTests {

    private static Villager meal(GameTestHelper h, long dayTime) {
        h.getLevel().setDayTime(dayTime);
        return h.spawnWithNoFreeWill(EntityType.VILLAGER, 4, 2, 4);
    }

    @GameTest(template = "empty", batch = "routine1", timeoutTicks = 200)
    public static void villagerEatsBreadAtDinner(GameTestHelper h) {
        Villager v = meal(h, 11500);
        h.succeedWhen(() -> h.assertTrue(v.getMainHandItem().is(Items.BREAD), "not eating at dinner"));
    }

    @GameTest(template = "empty", batch = "routine2", timeoutTicks = 200)
    public static void villagerEatsBreadAtBreakfast(GameTestHelper h) {
        Villager v = meal(h, 500);
        h.succeedWhen(() -> h.assertTrue(v.getMainHandItem().is(Items.BREAD), "not eating at breakfast"));
    }

    @GameTest(template = "empty", batch = "routine3", timeoutTicks = 200)
    public static void villagerDoesNotEatAtNight(GameTestHelper h) {
        Villager v = meal(h, 15000);
        h.runAfterDelay(100, () -> {
            h.assertTrue(v.getMainHandItem().isEmpty(), "holding " + v.getMainHandItem() + " at night");
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "routine4", timeoutTicks = 300)
    public static void breadIsPutAwayWhenTheMealEnds(GameTestHelper h) {
        Villager v = meal(h, 11950);
        h.runAfterDelay(20, () -> h.assertTrue(v.getMainHandItem().is(Items.BREAD), "never started eating"));
        h.runAfterDelay(160, () -> {
            h.assertTrue(v.getMainHandItem().isEmpty(), "still holding " + v.getMainHandItem() + " after dinner");
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "village1", timeoutTicks = 100)
    public static void villagesAreNamedSplitByDistanceAndPersist(GameTestHelper h) {
        var level = h.getLevel();
        var reg = new VillageRegistry(); // fresh: neighbouring tests found villages close to this one in the shared registry
        BlockPos a = h.absolutePos(new BlockPos(1, 2, 1));
        var home = reg.villageFor(level, a);
        h.assertTrue(home.name() != null && !home.name().isBlank(), "village has no name");
        h.assertTrue(reg.villageFor(level, a.offset(40, 0, 0)).equals(home), "a neighbour 40 blocks away got another village");
        var far = reg.villageFor(level, a.offset(400, 0, 0));
        h.assertTrue(!far.equals(home) && !far.name().equals(home.name()), "a place 400 blocks away shares the village or its name");

        var reloaded = VillageRegistry.load(reg.save(new net.minecraft.nbt.CompoundTag(), level.registryAccess()), level.registryAccess());
        h.assertTrue(reloaded.villages.contains(home) && reloaded.villages.contains(far), "villages lost on save and load");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "village2", timeoutTicks = 500)
    public static void villagerFoundsItsVillage(GameTestHelper h) {
        Villager v = h.spawnWithNoFreeWill(EntityType.VILLAGER, 4, 2, 4);
        h.succeedWhen(() -> h.assertTrue(VillageRegistry.get(h.getLevel()).villageAt(v.blockPosition(), VillageRegistry.VILLAGE_RADIUS) != null,
                "no village near the villager"));
    }

    @GameTest(template = "empty", batch = "stats1", timeoutTicks = 600)
    public static void statsCountVillagersBedsAndHomed(GameTestHelper h) {
        var state = net.minecraft.world.level.block.Blocks.RED_BED.defaultBlockState()
                .setValue(net.minecraft.world.level.block.BedBlock.FACING, net.minecraft.core.Direction.EAST);
        var foot = new BlockPos(2, 2, 2);
        h.setBlock(foot, state.setValue(net.minecraft.world.level.block.BedBlock.PART, net.minecraft.world.level.block.state.properties.BedPart.FOOT));
        h.setBlock(foot.east(), state.setValue(net.minecraft.world.level.block.BedBlock.PART, net.minecraft.world.level.block.state.properties.BedPart.HEAD));
        Villager v = h.spawnWithNoFreeWill(EntityType.VILLAGER, 4, 2, 4);
        h.succeedWhen(() -> {
            var village = VillageRegistry.get(h.getLevel()).villageAt(v.blockPosition(), VillageRegistry.VILLAGE_RADIUS);
            h.assertTrue(village != null, "no village");
            var s = io.github.gustathecreator.villagersoverhaul.village.VillageStats.compute(h.getLevel(), village);
            h.assertTrue(s.population() >= 1 && s.beds() >= 1 && s.homed() >= 1, "stats " + s);
        });
    }

    @GameTest(template = "empty", batch = "stock1", timeoutTicks = 100)
    public static void stockPersists(GameTestHelper h) {
        var level = h.getLevel();
        var reg = new VillageRegistry();
        var v = reg.villageFor(level, h.absolutePos(new BlockPos(1, 2, 1)));
        reg.stockOf(v).add("minecraft:bread", 7);
        var back = VillageRegistry.load(reg.save(new net.minecraft.nbt.CompoundTag(), level.registryAccess()), level.registryAccess());
        h.assertTrue(back.stockOf(v).count("minecraft:bread") == 7, "stock lost on save and load");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "names1", timeoutTicks = 500)
    public static void duplicateGeneratedNamesAreResolved(GameTestHelper h) {
        Villager a = h.spawnWithNoFreeWill(EntityType.VILLAGER, 3, 2, 4);
        Villager b = h.spawnWithNoFreeWill(EntityType.VILLAGER, 5, 2, 4);
        a.setCustomName(net.minecraft.network.chat.Component.literal("Wren"));
        b.setCustomName(net.minecraft.network.chat.Component.literal("Wren"));
        h.succeedWhen(() -> h.assertTrue(!a.getCustomName().getString().equals(b.getCustomName().getString()), "both are still " + a.getCustomName().getString()));
    }

    @GameTest(template = "empty", batch = "names2", timeoutTicks = 400)
    public static void playerGivenNamesAreNeverRenamed(GameTestHelper h) {
        Villager a = h.spawnWithNoFreeWill(EntityType.VILLAGER, 3, 2, 4);
        Villager b = h.spawnWithNoFreeWill(EntityType.VILLAGER, 5, 2, 4);
        a.setCustomName(net.minecraft.network.chat.Component.literal("Bob the Great"));
        b.setCustomName(net.minecraft.network.chat.Component.literal("Bob the Great"));
        h.runAfterDelay(300, () -> {
            h.assertTrue(a.getCustomName().getString().equals("Bob the Great") && b.getCustomName().getString().equals("Bob the Great"), "a player-given name was changed");
            h.succeed();
        });
    }
}
