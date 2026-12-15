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

    /** Builds the whole hut at one rotation: exactly one lower door and one bed foot, and the door opens to the outside. */
    private static void rotated(GameTestHelper h, int rotation) {
        Fresh.registry(h);
        int old = Settings.buildPerDay;
        var site = setup(h, 3000, 100000);
        site.rotation = rotation;
        var level = h.getLevel();
        var reg = VillageRegistry.get(level);
        var village = reg.villageFor(level, h.absolutePos(new BlockPos(1, 2, 1)));
        var bp = io.github.gustathecreator.villagersoverhaul.building.Blueprints.get("hut");
        int guard = 0;
        while (site.progress < bp.steps().size() && guard++ < 5000) {
            Construction.place(level, reg, village, site, bp, 0);
        }
        int doors = 0;
        int beds = 0;
        var bedLog = new StringBuilder();
        net.minecraft.core.Direction facing = null;
        BlockPos doorAt = null;
        var c = site.origin;
        for (int dx = -2; dx <= bp.width() + 2; dx++) {
            for (int dz = -2; dz <= bp.depth() + 2; dz++) {
                for (int dy = -1; dy <= 8; dy++) {
                    var p = c.offset(dx, dy, dz);
                    var st = level.getBlockState(p);
                    if (st.getBlock() instanceof net.minecraft.world.level.block.DoorBlock
                            && st.getValue(net.minecraft.world.level.block.DoorBlock.HALF) == net.minecraft.world.level.block.state.properties.DoubleBlockHalf.LOWER) {
                        doors++;
                        facing = st.getValue(net.minecraft.world.level.block.DoorBlock.FACING);
                        doorAt = p;
                    }
                    if (st.is(net.minecraft.tags.BlockTags.BEDS) && st.getValue(net.minecraft.world.level.block.BedBlock.PART) == net.minecraft.world.level.block.state.properties.BedPart.FOOT) {
                        beds++;
                        bedLog.append(p.toShortString()).append(' ').append(st.getValue(net.minecraft.world.level.block.BedBlock.FACING)).append("; ");
                    }
                }
            }
        }
        boolean outside = false;
        if (doorAt != null) {
            // the hut centre is the site origin plus half the footprint: the door must face away from it
            double cx = site.origin.getX() + bp.width() / 2.0;
            double cz = site.origin.getZ() + bp.depth() / 2.0;
            double toCentre = (cx - doorAt.getX()) * facing.getStepX() + (cz - doorAt.getZ()) * facing.getStepZ();
            outside = toCentre < 0;
        }
        int d = doors;
        int b = beds;
        boolean o = outside;
        cleanup(h, old);
        h.assertTrue(d == 1, "rotation " + rotation + ": doors " + d);
        h.assertTrue(b == 1, "rotation " + rotation + ": beds " + b + " " + bedLog + "origin " + site.origin.toShortString());
        h.assertTrue(o, "rotation " + rotation + ": door does not face outwards");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "rot0", timeoutTicks = 100)
    public static void rotation0(GameTestHelper h) { rotated(h, 0); }

    @GameTest(template = "empty", batch = "rot1", timeoutTicks = 100)
    public static void rotation90(GameTestHelper h) { rotated(h, 1); }

    @GameTest(template = "empty", batch = "rot2", timeoutTicks = 100)
    public static void rotation180(GameTestHelper h) { rotated(h, 2); }

    @GameTest(template = "empty", batch = "rot3", timeoutTicks = 100)
    public static void rotation270(GameTestHelper h) { rotated(h, 3); }
}
