package io.github.gustathecreator.villagersoverhaul.gametest;

import io.github.gustathecreator.villagersoverhaul.Constants;
import io.github.gustathecreator.villagersoverhaul.Settings;
import io.github.gustathecreator.villagersoverhaul.building.AutoBuild;
import io.github.gustathecreator.villagersoverhaul.building.BuildSite;
import io.github.gustathecreator.villagersoverhaul.building.Blueprints;
import io.github.gustathecreator.villagersoverhaul.building.Construction;
import io.github.gustathecreator.villagersoverhaul.building.Demolition;
import io.github.gustathecreator.villagersoverhaul.building.Obsolete;
import io.github.gustathecreator.villagersoverhaul.building.Priority;
import io.github.gustathecreator.villagersoverhaul.building.Terrain;
import io.github.gustathecreator.villagersoverhaul.village.Village;
import io.github.gustathecreator.villagersoverhaul.village.VillageNeeds;
import io.github.gustathecreator.villagersoverhaul.village.VillageRegistry;
import io.github.gustathecreator.villagersoverhaul.village.VillageStats;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Build priority, site limit, demolition, obsolete huts and terrain rules in the real world. Every test builds at the
 * same corner of its own test box, snapshots the ground around it and restores it, and clears its sites and stock.
 */
@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public class PriorityGameTests {
    private static final String[] BLOCKS = {"oak_planks", "acacia_planks", "spruce_planks", "cobblestone", "birch_planks", "jungle_planks", "mangrove_planks", "oak_log", "glass_pane", "oak_door", "red_bed", "acacia_log", "acacia_door", "spruce_log", "spruce_door", "jungle_log", "jungle_door", "birch_log", "birch_door", "mangrove_log", "mangrove_door"};

    /** Block states of the box around the corner: the ground the test may change. */
    private static Map<BlockPos, BlockState> snapshot(ServerLevel level, BlockPos c) {
        int gy = Terrain.groundY(level, c.getX(), c.getZ());
        var out = new HashMap<BlockPos, BlockState>();
        for (int dx = -12; dx <= 16; dx++) {
            for (int dz = -12; dz <= 16; dz++) {
                for (int dy = -5; dy <= 10; dy++) {
                    BlockPos p = new BlockPos(c.getX() + dx, gy + dy, c.getZ() + dz);
                    out.put(p, level.getBlockState(p));
                }
            }
        }
        return out;
    }

    private static void cleanup(ServerLevel level, VillageRegistry reg, Village village, BlockPos c, Map<BlockPos, BlockState> snap) {
        var stock = reg.stockOf(village);
        for (var e : new ArrayList<>(stock.view().entrySet())) {
            stock.take(e.getKey(), e.getValue());
        }
        reg.buildSitesOf(village).clear();
        reg.finishedOf(village).clear();
        snap.forEach((p, s) -> level.setBlock(p, s, 2));
        for (var v : level.getEntitiesOfClass(Villager.class, new AABB(c).inflate(40, 60, 40))) {
            v.discard();
        }
    }

    private static int total(io.github.gustathecreator.villagersoverhaul.village.VillageStock stock) {
        return stock.view().values().stream().mapToInt(Integer::intValue).sum();
    }

    /** A flat stone pad of width w at ground height gy, with air above it. */
    private static void pad(ServerLevel level, BlockPos c, int gy, int w) {
        for (int dx = 0; dx < w; dx++) {
            for (int dz = 0; dz < w; dz++) {
                level.setBlock(new BlockPos(c.getX() + dx, gy, c.getZ() + dz), Blocks.STONE.defaultBlockState(), 3);
                for (int dy = 1; dy <= 8; dy++) {
                    level.setBlock(new BlockPos(c.getX() + dx, gy + dy, c.getZ() + dz), Blocks.AIR.defaultBlockState(), 3);
                }
            }
        }
    }

    private static void bed(ServerLevel level, BlockPos foot) {
        var bed = Blocks.RED_BED.defaultBlockState().setValue(BedBlock.FACING, Direction.NORTH);
        level.setBlock(foot, bed.setValue(BedBlock.PART, BedPart.FOOT), 3);
        level.setBlock(foot.north(), bed.setValue(BedBlock.PART, BedPart.HEAD), 3);
    }

    @GameTest(template = "empty", batch = "prio217", timeoutTicks = 300)
    public static void foodShortMovesTheFarmAheadOfAHalfBuiltHut(GameTestHelper h) {
        Fresh.registry(h);
        var level = h.getLevel();
        var reg = VillageRegistry.get(level);
        var c = h.absolutePos(new BlockPos(2, 2, 2));
        var village = reg.villageFor(level, c);
        var snap = snapshot(level, c);
        var stock = reg.stockOf(village);
        // two villagers and two beds in range: beds cover the population, so only food can make the farm urgent
        h.spawnWithNoFreeWill(EntityType.VILLAGER, 1, 2, 1);
        h.spawnWithNoFreeWill(EntityType.VILLAGER, 1, 2, 2);
        bed(level, c.offset(-10, 0, -10));
        bed(level, c.offset(-10, 0, -6));
        for (String id : BLOCKS) {
            stock.add("minecraft:" + id, 200);
        }
        stock.add("minecraft:bread", 8); // 2 villagers x 4 food: exactly enough
        var hut = Construction.start(level, reg, "hut", c.getX(), c.getZ());
        var farm = Construction.start(level, reg, "farm_plot", c.getX() - 10, c.getZ());
        var bp = Blueprints.get("hut");
        for (int i = 0; i < 3 && hut != null; i++) {
            Construction.place(level, reg, village, hut, bp, 0);
        }
        boolean bedsFine = VillageStats.compute(level, village).bedShortage() == 0;
        String firstFed = Priority.order(level, reg, village).get(0).blueprint;
        for (String food : VillageNeeds.FOOD) {
            stock.take(food, stock.count(food));
        }
        String firstHungry = Priority.order(level, reg, village).get(0).blueprint;
        int progress = hut == null ? -1 : hut.progress;
        cleanup(level, reg, village, c, snap);
        h.assertTrue(farm != null && hut != null, "sites not started");
        h.assertTrue(bedsFine, "setup: beds still short");
        h.assertTrue(progress > 0, "hut not under way: " + progress);
        h.assertTrue("hut".equals(firstFed), "food fine but " + firstFed + " first");
        h.assertTrue("farm_plot".equals(firstHungry), "food short but " + firstHungry + " first");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "site207", timeoutTicks = 200)
    public static void maxSitesStopsAutoStartOnlyNotTheCommand(GameTestHelper h) {
        Fresh.registry(h);
        var level = h.getLevel();
        var reg = VillageRegistry.get(level);
        var c = h.absolutePos(new BlockPos(2, 2, 2));
        var village = reg.villageFor(level, c);
        var snap = snapshot(level, c);
        int oldMax = Settings.maxSites;
        Settings.maxSites = 1;
        var first = Construction.start(level, reg, "hut", c.getX(), c.getZ());
        var auto = AutoBuild.tick(level, reg, village);
        int afterAuto = reg.buildSitesOf(village).size();
        // the /villagers build command calls Construction.start directly: it is not limited by maxSites
        var manual = Construction.start(level, reg, "farm_plot", c.getX() - 10, c.getZ());
        int afterManual = reg.buildSitesOf(village).size();
        Settings.maxSites = oldMax;
        cleanup(level, reg, village, c, snap);
        h.assertTrue(first != null, "hut not started");
        h.assertTrue(auto == null && afterAuto == 1, "auto start past maxSites: " + afterAuto + " sites");
        h.assertTrue(manual != null && afterManual == 2, "manual start refused at maxSites: " + afterManual + " sites");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "demo209", timeoutTicks = 200)
    public static void demolishRemovesTheNearestSite(GameTestHelper h) {
        Fresh.registry(h);
        var level = h.getLevel();
        var reg = VillageRegistry.get(level);
        var c = h.absolutePos(new BlockPos(2, 2, 2));
        var village = reg.villageFor(level, c);
        var snap = snapshot(level, c);
        var near = Construction.start(level, reg, "hut", c.getX(), c.getZ());
        var far = Construction.start(level, reg, "farm_plot", c.getX() - 10, c.getZ());
        var nearest = Demolition.nearest(reg, village, near.origin.offset(1, 0, 1));
        Demolition.demolish(level, reg, village, near);
        var left = new ArrayList<>(reg.buildSitesOf(village));
        var nowNearest = Demolition.nearest(reg, village, near.origin.offset(1, 0, 1));
        cleanup(level, reg, village, c, snap);
        h.assertTrue(nearest == near, "nearest site is not the hut");
        h.assertTrue(left.size() == 1 && left.get(0) == far, "demolish left " + left.size() + " sites");
        h.assertTrue(nowNearest == far, "next nearest is not the farm");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "refund213", timeoutTicks = 400)
    public static void refundMatchesExactlyWhatWasPaid(GameTestHelper h) {
        Fresh.registry(h);
        var level = h.getLevel();
        var reg = VillageRegistry.get(level);
        var c = h.absolutePos(new BlockPos(2, 2, 2));
        var village = reg.villageFor(level, c);
        var snap = snapshot(level, c);
        var stock = reg.stockOf(village);
        for (String id : BLOCKS) {
            stock.add("minecraft:" + id, 200);
        }
        var bp = Blueprints.get("hut");
        var site = Construction.start(level, reg, "hut", c.getX(), c.getZ());
        int guard = 0;
        while (site.progress < 60 && guard++ < 200) {
            if (Construction.place(level, reg, village, site, bp, 0) == Construction.Step.BLOCKED) {
                break;
            }
        }
        int paid = site.paid.cardinality();
        int before = total(stock);
        int refunded = Demolition.demolish(level, reg, village, site);
        int after = total(stock);
        cleanup(level, reg, village, c, snap);
        h.assertTrue(paid > 0, "nothing was paid for");
        h.assertTrue(refunded == paid, "refunded " + refunded + " but paid " + paid);
        h.assertTrue(after - before == refunded, "stock changed by " + (after - before) + ", refund " + refunded);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "obsolete211", timeoutTicks = 200)
    public static void emptyHutTurnsObsoleteAfterTheSettingDays(GameTestHelper h) {
        Fresh.registry(h);
        var level = h.getLevel();
        var reg = VillageRegistry.get(level);
        var c = h.absolutePos(new BlockPos(2, 2, 2));
        var village = reg.villageFor(level, c);
        var snap = snapshot(level, c);
        var hut = new BuildSite("hut", new BlockPos(c.getX(), Terrain.surface(level, c.getX(), c.getZ()), c.getZ()), "plains", Blueprints.get("hut").steps().size());
        reg.finishedOf(village).add(hut);
        int oldDays = Settings.obsoleteDays;
        Settings.obsoleteDays = 2;
        Obsolete.tick(reg, village);
        boolean notYet = !Obsolete.is(hut);
        Obsolete.tick(reg, village);
        int days = hut.emptyDays;
        boolean obsolete = Obsolete.is(hut);
        Settings.obsoleteDays = oldDays;
        cleanup(level, reg, village, c, snap);
        h.assertTrue(notYet, "obsolete after one empty day");
        h.assertTrue(days == 2, "empty days " + days);
        h.assertTrue(obsolete, "not obsolete after 2 of 2 days");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "block175", timeoutTicks = 200)
    public static void logInTheFootprintBlocksWithItsName(GameTestHelper h) {
        Fresh.registry(h);
        var level = h.getLevel();
        var reg = VillageRegistry.get(level);
        var c = h.absolutePos(new BlockPos(2, 2, 2));
        var village = reg.villageFor(level, c);
        var snap = snapshot(level, c);
        var bp = Blueprints.get("hut");
        var site = Construction.start(level, reg, "hut", c.getX(), c.getZ());
        var step0 = Construction.nextPos(site);
        level.setBlock(step0, Blocks.DARK_OAK_LOG.defaultBlockState(), 3);
        var blocker = Construction.blocker(level, site);
        var result = Construction.place(level, reg, village, site, bp, 0);
        var line = Construction.status(level, reg.stockOf(village), site);
        int progress = site.progress;
        cleanup(level, reg, village, c, snap);
        h.assertTrue("dark_oak_log".equals(blocker), "blocker is " + blocker);
        h.assertTrue(result == Construction.Step.BLOCKED && progress == 0, "log was built over: " + result);
        h.assertTrue(line.endsWith("blocked by dark_oak_log"), "status: " + line);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "plant175", timeoutTicks = 200)
    public static void plantsAndNaturalGroundAboveTheFloorAreCleared(GameTestHelper h) {
        Fresh.registry(h);
        var level = h.getLevel();
        var reg = VillageRegistry.get(level);
        var c = h.absolutePos(new BlockPos(2, 2, 2));
        var village = reg.villageFor(level, c);
        var snap = snapshot(level, c);
        boolean oldLevel = Settings.levelTerrain;
        Settings.levelTerrain = true;
        var bp = Blueprints.get("hut");
        for (String id : BLOCKS) {
            reg.stockOf(village).add("minecraft:" + id, 200);
        }
        var site = Construction.start(level, reg, "hut", c.getX(), c.getZ());
        var floor = Construction.nextPos(site);
        level.setBlock(floor, Blocks.DIRT.defaultBlockState(), 3);
        level.setBlock(floor.above(), Blocks.SHORT_GRASS.defaultBlockState(), 3);
        level.setBlock(floor.above(2), Blocks.DIRT.defaultBlockState(), 3);
        var result = Construction.place(level, reg, village, site, bp, 0);
        boolean cleared = level.getBlockState(floor.above()).isAir() && level.getBlockState(floor.above(2)).isAir();
        Settings.levelTerrain = oldLevel;
        cleanup(level, reg, village, c, snap);
        h.assertTrue(result != Construction.Step.BLOCKED, "floor blocked: " + result);
        h.assertTrue(cleared, "grass or dirt left above the floor");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "level178", timeoutTicks = 300)
    public static void slopeOfFourIsLevelledButFiveIsRejected(GameTestHelper h) {
        Fresh.registry(h);
        var level = h.getLevel();
        var reg = VillageRegistry.get(level);
        var c = h.absolutePos(new BlockPos(2, 2, 2));
        var village = reg.villageFor(level, c);
        var snap = snapshot(level, c);
        var bp = Blueprints.get("hut");
        int w = Math.max(bp.width(), bp.depth());
        int gy = Terrain.groundY(level, c.getX(), c.getZ());
        boolean oldLevel = Settings.levelTerrain;
        pad(level, c, gy, w);
        int rise = c.getX() + w - 1;
        for (int y = gy + 1; y <= gy + 4; y++) {
            level.setBlock(new BlockPos(rise, y, c.getZ()), Blocks.STONE.defaultBlockState(), 3);
        }
        Settings.levelTerrain = true;
        boolean levelled = AutoBuild.fits(level, reg, village, bp, c.getX(), c.getZ());
        Settings.levelTerrain = false;
        boolean rejectedWithoutLevelling = !AutoBuild.fits(level, reg, village, bp, c.getX(), c.getZ());
        Settings.levelTerrain = true;
        level.setBlock(new BlockPos(rise, gy + 5, c.getZ()), Blocks.STONE.defaultBlockState(), 3);
        boolean tooSteep = !AutoBuild.fits(level, reg, village, bp, c.getX(), c.getZ());
        Settings.levelTerrain = oldLevel;
        cleanup(level, reg, village, c, snap);
        h.assertTrue(levelled, "slope of 4 not levelled");
        h.assertTrue(rejectedWithoutLevelling, "slope of 4 accepted without levelling");
        h.assertTrue(tooSteep, "slope of 5 accepted");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "top185", timeoutTicks = 200)
    public static void siteNeverGoesOnTopOfAPlayerBuilding(GameTestHelper h) {
        Fresh.registry(h);
        var level = h.getLevel();
        var reg = VillageRegistry.get(level);
        var c = h.absolutePos(new BlockPos(2, 2, 2));
        var village = reg.villageFor(level, c);
        var snap = snapshot(level, c);
        var bp = Blueprints.get("hut");
        int w = Math.max(bp.width(), bp.depth());
        int gy = Terrain.groundY(level, c.getX(), c.getZ());
        pad(level, c, gy, w);
        boolean freeGround = AutoBuild.fits(level, reg, village, bp, c.getX(), c.getZ());
        for (int dx = 0; dx < w; dx++) {
            for (int dz = 0; dz < w; dz++) {
                for (int dy = 1; dy <= 3; dy++) {
                    level.setBlock(new BlockPos(c.getX() + dx, gy + dy, c.getZ() + dz), Blocks.OAK_PLANKS.defaultBlockState(), 3);
                }
            }
        }
        boolean onTop = AutoBuild.fits(level, reg, village, bp, c.getX(), c.getZ());
        cleanup(level, reg, village, c, snap);
        h.assertTrue(freeGround, "setup: flat pad does not fit");
        h.assertTrue(!onTop, "site fits on top of a building");
        h.succeed();
    }
}
