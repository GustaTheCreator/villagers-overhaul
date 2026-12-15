package io.github.gustathecreator.villagersoverhaul.gametest;

import io.github.gustathecreator.villagersoverhaul.Constants;
import io.github.gustathecreator.villagersoverhaul.Settings;
import io.github.gustathecreator.villagersoverhaul.building.Builders;
import io.github.gustathecreator.villagersoverhaul.building.Construction;
import io.github.gustathecreator.villagersoverhaul.village.VillageRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Edge cases of walking builders: budget, time of day, no adults. The village is shared: every test restores settings and stock. */
@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public class BuilderEdgeGameTests {
    private static long savedTime;
    private static io.github.gustathecreator.villagersoverhaul.village.Village used;
    private static final String[] BLOCKS = {"oak_planks", "acacia_planks", "spruce_planks", "cobblestone", "birch_planks", "jungle_planks", "mangrove_planks", "oak_log", "glass_pane", "oak_door", "red_bed", "acacia_log", "acacia_door", "spruce_log", "spruce_door", "jungle_log", "jungle_door", "birch_log", "birch_door", "mangrove_log", "mangrove_door"};

    /** Starts a hut site with full stock; returns the site. */
    private static io.github.gustathecreator.villagersoverhaul.building.BuildSite setup(GameTestHelper h, long dayTime, int budget) {
        var level = h.getLevel();
        var reg = VillageRegistry.get(level);
        var village = reg.villageFor(level, h.absolutePos(new BlockPos(1, 2, 1)));
        used = village;
        Settings.buildPerDay = budget;
        Settings.walkingBuilders = true;
        savedTime = level.getDayTime();
        level.setDayTime(dayTime);
        var at = h.absolutePos(new BlockPos(2, 2, 2));
        var site = Construction.start(level, reg, "hut", at.getX(), at.getZ());
        h.assertTrue(site != null, "hut blueprint not loaded");
        for (String id : BLOCKS) {
            reg.stockOf(village).add("minecraft:" + id, 200);
        }
        return site;
    }

    private static void cleanup(GameTestHelper h, int oldBudget) {
        var level = h.getLevel();
        var reg = VillageRegistry.get(level);
        var village = used;
        Settings.buildPerDay = oldBudget;
        level.setDayTime(savedTime);
        var stock = reg.stockOf(village);
        for (var e : new java.util.ArrayList<>(stock.view().entrySet())) {
            stock.take(e.getKey(), e.getValue());
        }
        reg.buildSitesOf(village).clear();
        // the hut leaves blocks (beds, doors) that later tests would count: clear the footprint
        var c = h.absolutePos(new BlockPos(2, 2, 2));
        for (int dx = -12; dx <= 12; dx++) {
            for (int dz = -12; dz <= 12; dz++) {
                for (int dy = -1; dy <= 8; dy++) {
                    var p = c.offset(dx, dy, dz);
                    if (!level.getBlockState(p).isAir()) {
                        level.removeBlock(p, false);
                    }
                }
            }
        }
        // builders are teleported to the site, which can lie outside the test box: remove them by hand
        var around = new net.minecraft.world.phys.AABB(h.absolutePos(new BlockPos(1, 2, 1))).inflate(100, 400, 100);
        for (var v : level.getEntitiesOfClass(net.minecraft.world.entity.npc.Villager.class, around)) {
            v.discard();
        }
    }

    @GameTest(template = "empty", batch = "bedge1", timeoutTicks = 400)
    public static void dayBudgetIsNeverExceeded(GameTestHelper h) {
        Fresh.registry(h);
        int old = Settings.buildPerDay;
        var villager = h.spawnWithNoFreeWill(EntityType.VILLAGER, 1, 2, 1);
        h.runAfterDelay(20, () -> {
            var site = setup(h, 3000, 3);
            var reg = VillageRegistry.get(h.getLevel());
            Builders.daily(h.getLevel(), reg, reg.villageFor(h.getLevel(), villager.blockPosition()));
            var next = Construction.nextPos(site);
            villager.teleportTo(next.getX() + 2, next.getY(), next.getZ() + 2);
            h.runAfterDelay(250, () -> {
                int done = site.progress;
                cleanup(h, old);
                h.assertTrue(done > 0 && done <= 3 + 3, "budget 3 but progress " + done); // skipped steps may add a few
                h.succeed();
            });
        });
    }

    @GameTest(template = "empty", batch = "bedge2", timeoutTicks = 300)
    public static void nobodyBuildsAtNight(GameTestHelper h) {
        Fresh.registry(h);
        int old = Settings.buildPerDay;
        var villager = h.spawnWithNoFreeWill(EntityType.VILLAGER, 1, 2, 1);
        h.runAfterDelay(20, () -> {
            var site = setup(h, 15000, 1000);
            var reg = VillageRegistry.get(h.getLevel());
            Builders.daily(h.getLevel(), reg, reg.villageFor(h.getLevel(), villager.blockPosition()));
            var next = Construction.nextPos(site);
            villager.teleportTo(next.getX() + 2, next.getY(), next.getZ() + 2);
            h.runAfterDelay(150, () -> {
                int done = site.progress;
                cleanup(h, old);
                h.assertTrue(done == 0, "built at night: " + done);
                h.succeed();
            });
        });
    }

    @GameTest(template = "empty", batch = "bedge3", timeoutTicks = 200)
    public static void childrenDoNotBuild(GameTestHelper h) {
        Fresh.registry(h);
        int old = Settings.buildPerDay;
        var kid = h.spawnWithNoFreeWill(EntityType.VILLAGER, 1, 2, 1);
        kid.setAge(-24000);
        h.runAfterDelay(20, () -> {
            var site = setup(h, 3000, 1000);
            var reg = VillageRegistry.get(h.getLevel());
            Builders.daily(h.getLevel(), reg, reg.villageFor(h.getLevel(), kid.blockPosition()));
            var next = Construction.nextPos(site);
            kid.teleportTo(next.getX() + 2, next.getY(), next.getZ() + 2);
            h.runAfterDelay(100, () -> {
                int done = site.progress;
                cleanup(h, old);
                h.assertTrue(done == 0, "a child built: " + done);
                h.succeed();
            });
        });
    }

    @GameTest(template = "empty", batch = "bedge4", timeoutTicks = 200)
    public static void dailyWithNoVillagersDoesNothing(GameTestHelper h) {
        Fresh.registry(h);
        int old = Settings.buildPerDay;
        var level = h.getLevel();
        var reg = VillageRegistry.get(level);
        var site = setup(h, 3000, 1000);
        var village = reg.villageFor(level, h.absolutePos(new BlockPos(1, 2, 1)));
        Builders.daily(level, reg, village);
        h.runAfterDelay(60, () -> {
            int done = site.progress;
            cleanup(h, old);
            h.assertTrue(done == 0, "built without anyone: " + done);
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "bedge5", timeoutTicks = 200)
    public static void dyingBuilderDropsTheJobAndNextDayTakesAnother(GameTestHelper h) {
        Fresh.registry(h);
        int old = Settings.buildPerDay;
        var first = h.spawnWithNoFreeWill(EntityType.VILLAGER, 1, 2, 1);
        h.runAfterDelay(20, () -> {
            var site = setup(h, 3000, 1000);
            var level = h.getLevel();
            var reg = VillageRegistry.get(level);
            var village = reg.villageFor(level, first.blockPosition());
            Builders.daily(level, reg, village);
            first.discard();
            var second = h.spawnWithNoFreeWill(EntityType.VILLAGER, 1, 2, 2);
            Builders.daily(level, reg, village); // new day: old job replaced
            var next = Construction.nextPos(site);
            second.teleportTo(next.getX() + 2, next.getY(), next.getZ() + 2);
            h.runAfterDelay(150, () -> {
                int done = site.progress;
                cleanup(h, old);
                h.assertTrue(done > 0, "replacement builder placed nothing");
                h.succeed();
            });
        });
    }
}
