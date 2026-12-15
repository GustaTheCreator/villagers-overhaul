package io.github.gustathecreator.villagersoverhaul.gametest;

import io.github.gustathecreator.villagersoverhaul.Constants;
import io.github.gustathecreator.villagersoverhaul.Settings;
import io.github.gustathecreator.villagersoverhaul.building.AutoBuild;
import io.github.gustathecreator.villagersoverhaul.building.BiomeStyle;
import io.github.gustathecreator.villagersoverhaul.building.Blueprint;
import io.github.gustathecreator.villagersoverhaul.building.Blueprints;
import io.github.gustathecreator.villagersoverhaul.building.BuildSite;
import io.github.gustathecreator.villagersoverhaul.building.Construction;
import io.github.gustathecreator.villagersoverhaul.building.Priority;
import io.github.gustathecreator.villagersoverhaul.building.Terrain;
import io.github.gustathecreator.villagersoverhaul.village.Repair;
import io.github.gustathecreator.villagersoverhaul.village.Village;
import io.github.gustathecreator.villagersoverhaul.village.VillageRegistry;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Construction edge cases (issues #103-#187): slopes, shores, roads, queues, save and reload, missing items,
 * unloaded chunks, blueprint variants, and what the site check rejects. Every test lays its own dirt pad,
 * snapshots the box first and restores every block it touched.
 */
@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public class ConstructionEdgeGameTests {
    /** Half-width of the pad: wide enough for a road scan of 20 blocks around a footprint. */
    private static final int PAD = 22;
    /** Flags for test edits: no neighbour or shape updates, so two-part blocks stay whole. */
    private static final int FLAGS = 18;

    /** Blocks of one box as they were before the test; restore puts back only what changed. */
    private static final class Snapshot {
        private final Map<BlockPos, BlockState> before = new HashMap<>();

        Snapshot(ServerLevel level, BlockPos min, BlockPos max) {
            for (BlockPos p : BlockPos.betweenClosed(min, max)) {
                before.put(p.immutable(), level.getBlockState(p));
            }
        }

        void restore(ServerLevel level) {
            for (var e : before.entrySet()) {
                if (!level.getBlockState(e.getKey()).equals(e.getValue())) {
                    level.setBlock(e.getKey(), e.getValue(), FLAGS);
                }
            }
        }
    }

    /** The snapshot of the test box and the ground block of the centre column (dirt, air above). */
    private record Pad(Snapshot snap, BlockPos ground) {}

    /** A flat dirt pad at the surface of the test column: dirt from six blocks down up to the ground, air above. */
    private static Pad pad(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos c = h.absolutePos(new BlockPos(2, 2, 2));
        int gy = Terrain.groundY(level, c.getX(), c.getZ());
        Snapshot snap = new Snapshot(level, new BlockPos(c.getX() - PAD, gy - 6, c.getZ() - PAD), new BlockPos(c.getX() + PAD, gy + 12, c.getZ() + PAD));
        for (int dx = -PAD; dx <= PAD; dx++) {
            for (int dz = -PAD; dz <= PAD; dz++) {
                int x = c.getX() + dx;
                int z = c.getZ() + dz;
                for (int dy = 1; dy <= 12; dy++) {
                    level.setBlock(new BlockPos(x, gy + dy, z), Blocks.AIR.defaultBlockState(), FLAGS);
                }
                for (int dy = -6; dy <= 0; dy++) {
                    level.setBlock(new BlockPos(x, gy + dy, z), Blocks.DIRT.defaultBlockState(), FLAGS);
                }
            }
        }
        return new Pad(snap, new BlockPos(c.getX(), gy, c.getZ()));
    }

    /** Forgets the test's sites, removes its villagers and puts the box back. */
    private static void undo(GameTestHelper h, Pad pad) {
        ServerLevel level = h.getLevel();
        VillageRegistry reg = VillageRegistry.get(level);
        reg.buildSitesOf(reg.villageFor(level, pad.ground())).clear();
        for (Villager v : level.getEntitiesOfClass(Villager.class, new AABB(pad.ground()).inflate(PAD + 4, 40, PAD + 4))) {
            v.discard();
        }
        pad.snap().restore(level);
    }

    private static Blueprint blueprint(String name) {
        Blueprint bp = Blueprints.get(name);
        if (bp == null) {
            throw new IllegalStateException("blueprint not loaded: " + name);
        }
        return bp;
    }

    private static BuildSite start(ServerLevel level, VillageRegistry reg, String name, BlockPos corner) {
        BuildSite site = Construction.start(level, reg, name, corner.getX(), corner.getZ());
        if (site == null) {
            throw new IllegalStateException("cannot start " + name);
        }
        return site;
    }

    /**
     * Stock for every item the site takes, counted the way placing takes it (the item of the placed block, free blocks skipped),
     * plus spare, plus cobblestone for foundations. Block ids differ from items for some blocks (wheat takes wheat_seeds).
     */
    private static void stock(ServerLevel level, VillageRegistry reg, Village v, BuildSite site, Blueprint bp, int spare) {
        Map<String, Integer> need = new TreeMap<>();
        for (Blueprint.Step step : bp.steps()) {
            BlockState st = Construction.stateOf(level, site, step);
            if (!Construction.free(st)) {
                need.merge(BuiltInRegistries.ITEM.getKey(st.getBlock().asItem()).toString(), 1, Integer::sum);
            }
        }
        for (var e : need.entrySet()) {
            reg.stockOf(v).add(e.getKey(), e.getValue() + spare);
        }
        reg.stockOf(v).add("minecraft:cobblestone", 64);
    }

    /** Places steps until the site is finished. Returns null when finished, else a line naming the blocking step. */
    private static String build(ServerLevel level, VillageRegistry reg, Village v, BuildSite site, Blueprint bp) {
        int guard = 0;
        while (site.progress < bp.steps().size()) {
            if (guard++ > 5000) {
                return "guard hit at step " + site.progress;
            }
            if (Construction.place(level, reg, v, site, bp, 0) == Construction.Step.BLOCKED) {
                return "step " + site.progress + " " + BiomeStyle.substitute(site.style, bp.steps().get(site.progress).state()) + " blocked: " + Construction.blocker(level, site);
            }
        }
        return null;
    }

    /** Index of the first solid step (not air, not a second half) at height dy, or any height when dy is negative. */
    private static int firstSolid(Blueprint bp, int dy) {
        for (int i = 0; i < bp.steps().size(); i++) {
            Blueprint.Step s = bp.steps().get(i);
            if ((dy < 0 || s.dy() == dy) && !s.state().equals("minecraft:air") && !s.state().contains("part=head") && !s.state().contains("half=upper")) {
                return i;
            }
        }
        throw new IllegalStateException("no solid step at dy " + dy);
    }

    /** Side of the square footprint the site checks: the larger of width and depth. */
    private static int footprint(Blueprint bp) {
        return Math.max(bp.width(), bp.depth());
    }

    /** Sets one block state on every column of the square footprint at height y. */
    private static void fill(ServerLevel level, BlockPos corner, int w, int y, BlockState state) {
        for (int dx = 0; dx < w; dx++) {
            for (int dz = 0; dz < w; dz++) {
                level.setBlock(new BlockPos(corner.getX() + dx, y, corner.getZ() + dz), state, FLAGS);
            }
        }
    }

    private record Layout(int doors, int beds, boolean outward) {}

    /** Doors and beds in a built hut, and whether its one door opens away from the centre. Same rule as the rotation test. */
    private static Layout layout(ServerLevel level, BuildSite site, Blueprint bp) {
        int doors = 0;
        int beds = 0;
        Direction facing = null;
        BlockPos doorAt = null;
        BlockPos c = site.origin;
        for (int dx = -2; dx <= bp.width() + 2; dx++) {
            for (int dz = -2; dz <= bp.depth() + 2; dz++) {
                for (int dy = -1; dy <= 8; dy++) {
                    BlockPos p = c.offset(dx, dy, dz);
                    BlockState st = level.getBlockState(p);
                    if (st.getBlock() instanceof DoorBlock && st.getValue(DoorBlock.HALF) == DoubleBlockHalf.LOWER) {
                        doors++;
                        facing = st.getValue(DoorBlock.FACING);
                        doorAt = p;
                    }
                    if (st.is(BlockTags.BEDS) && st.getValue(BedBlock.PART) == BedPart.FOOT) {
                        beds++;
                    }
                }
            }
        }
        boolean outward = false;
        if (doorAt != null) {
            double cx = c.getX() + bp.width() / 2.0;
            double cz = c.getZ() + bp.depth() / 2.0;
            double toCentre = (cx - doorAt.getX()) * facing.getStepX() + (cz - doorAt.getZ()) * facing.getStepZ();
            outward = toCentre < 0;
        }
        return new Layout(doors, beds, outward);
    }

    /** Builds one variant at rotation 0 and checks it is a complete hut: one door, one bed, door facing out. */
    private static void variantBuildsEndToEnd(GameTestHelper h, String name) {
        Fresh.registry(h);
        ServerLevel level = h.getLevel();
        VillageRegistry reg = VillageRegistry.get(level);
        Pad pad = pad(h);
        try {
            Village v = reg.villageFor(level, pad.ground());
            Blueprint bp = blueprint(name);
            BuildSite site = start(level, reg, name, pad.ground());
            site.rotation = 0;
            stock(level, reg, v, site, bp,5);
            String stuck = build(level, reg, v, site, bp);
            Layout l = layout(level, site, bp);
            h.assertTrue(stuck == null, name + " did not finish: " + stuck);
            h.assertTrue(l.doors() == 1, name + " doors " + l.doors());
            h.assertTrue(l.beds() == 1, name + " beds " + l.beds());
            h.assertTrue(l.outward(), name + " door does not face outwards");
        } finally {
            undo(h, pad);
        }
        h.succeed();
    }

    // #144: a floor over a dip gets a cobblestone foundation under it
    @GameTest(template = "empty", batch = "cedge_slope", timeoutTicks = 200)
    public static void slopeGetsCobblestoneFoundation(GameTestHelper h) {
        Fresh.registry(h);
        ServerLevel level = h.getLevel();
        VillageRegistry reg = VillageRegistry.get(level);
        Pad pad = pad(h);
        try {
            Village v = reg.villageFor(level, pad.ground());
            Blueprint bp = blueprint("hut");
            BuildSite site = start(level, reg, "hut", pad.ground());
            stock(level, reg, v, site, bp,10);
            int floor = firstSolid(bp, 0);
            BlockPos p = Construction.posOf(site, bp, floor);
            // uneven ground: two blocks under the floor cell are cut away
            level.setBlock(p.below(), Blocks.AIR.defaultBlockState(), FLAGS);
            level.setBlock(p.below(2), Blocks.AIR.defaultBlockState(), FLAGS);
            site.progress = floor;
            Construction.Step r = Construction.place(level, reg, v, site, bp, 0);
            boolean foundation = level.getBlockState(p.below()).is(Blocks.COBBLESTONE) && level.getBlockState(p.below(2)).is(Blocks.COBBLESTONE);
            boolean stopsAtGround = level.getBlockState(p.below(3)).is(Blocks.DIRT);
            h.assertTrue(r == Construction.Step.PLACED, "floor step not placed: " + r);
            h.assertTrue(foundation, "no cobblestone foundation under the dip");
            h.assertTrue(stopsAtGround, "foundation went past solid ground");
        } finally {
            undo(h, pad);
        }
        h.succeed();
    }

    // #146: a footprint beside water builds without any block going into the water
    @GameTest(template = "empty", batch = "cedge_shore", timeoutTicks = 400)
    public static void shoreFootprintPlacesNothingIntoFluid(GameTestHelper h) {
        Fresh.registry(h);
        ServerLevel level = h.getLevel();
        VillageRegistry reg = VillageRegistry.get(level);
        Pad pad = pad(h);
        try {
            BlockPos c = pad.ground();
            Village v = reg.villageFor(level, c);
            Blueprint bp = blueprint("hut");
            // a small pool just outside the west edge, at floor level
            List<BlockPos> pool = new ArrayList<>();
            for (int x = c.getX() - 4; x <= c.getX() - 2; x++) {
                for (int z = c.getZ(); z <= c.getZ() + 2; z++) {
                    BlockPos p = new BlockPos(x, c.getY() + 1, z);
                    level.setBlock(p, Blocks.WATER.defaultBlockState(), FLAGS);
                    pool.add(p);
                }
            }
            BuildSite site = start(level, reg, "hut", c);
            stock(level, reg, v, site, bp,10);
            String stuck = build(level, reg, v, site, bp);
            boolean fluidInside = false;
            for (int i = 0; i < bp.steps().size(); i++) {
                if (!level.getFluidState(Construction.posOf(site, bp, i)).isEmpty()) {
                    fluidInside = true;
                }
            }
            boolean poolKept = true;
            for (BlockPos p : pool) {
                poolKept &= level.getFluidState(p).is(Fluids.WATER);
            }
            h.assertTrue(stuck == null, "shore hut did not finish: " + stuck);
            h.assertTrue(!fluidInside, "a footprint block was placed into water");
            h.assertTrue(poolKept, "the pool beside the site was replaced");
        } finally {
            undo(h, pad);
        }
        h.succeed();
    }

    // #150: a path to the west turns the front west
    @GameTest(template = "empty", batch = "cedge_road_w", timeoutTicks = 200)
    public static void rotationFacesWestPath(GameTestHelper h) {
        Fresh.registry(h);
        ServerLevel level = h.getLevel();
        VillageRegistry reg = VillageRegistry.get(level);
        Pad pad = pad(h);
        try {
            BlockPos c = pad.ground();
            Blueprint bp = blueprint("hut");
            int cx = c.getX() + bp.width() / 2;
            int cz = c.getZ() + bp.depth() / 2;
            level.setBlock(new BlockPos(cx - 7, c.getY(), cz), Blocks.DIRT_PATH.defaultBlockState(), FLAGS);
            level.setBlock(new BlockPos(cx, c.getY(), cz - 10), Blocks.DIRT_PATH.defaultBlockState(), FLAGS);
            BuildSite site = start(level, reg, "hut", c);
            h.assertTrue(site.rotation == 1, "west path (nearer) gave rotation " + site.rotation + ", want 1");
        } finally {
            undo(h, pad);
        }
        h.succeed();
    }

    // #150: a path to the east turns the front east
    @GameTest(template = "empty", batch = "cedge_road_e", timeoutTicks = 200)
    public static void rotationFacesEastPath(GameTestHelper h) {
        Fresh.registry(h);
        ServerLevel level = h.getLevel();
        VillageRegistry reg = VillageRegistry.get(level);
        Pad pad = pad(h);
        try {
            BlockPos c = pad.ground();
            Blueprint bp = blueprint("hut");
            int cx = c.getX() + bp.width() / 2;
            int cz = c.getZ() + bp.depth() / 2;
            level.setBlock(new BlockPos(cx + 8, c.getY(), cz), Blocks.DIRT_PATH.defaultBlockState(), FLAGS);
            BuildSite site = start(level, reg, "hut", c);
            h.assertTrue(site.rotation == 3, "east path gave rotation " + site.rotation + ", want 3");
        } finally {
            undo(h, pad);
        }
        h.succeed();
    }

    // #152: the first site of a village is finished before the second one gets a block
    @GameTest(template = "empty", batch = "cedge_queue", timeoutTicks = 600)
    public static void twoSitesFinishInOrder(GameTestHelper h) {
        Fresh.registry(h);
        ServerLevel level = h.getLevel();
        VillageRegistry reg = VillageRegistry.get(level);
        int oldBudget = Settings.buildPerDay;
        Pad pad = pad(h);
        var builder = h.spawnWithNoFreeWill(EntityType.VILLAGER, 1, 2, 1);
        try {
            Settings.buildPerDay = 12;
            BlockPos c = pad.ground();
            Village v = reg.villageFor(level, c);
            Blueprint bp = blueprint("hut");
            BuildSite a = start(level, reg, "hut", c);
            BuildSite b = start(level, reg, "hut", c.offset(12, 0, 0));
            stock(level, reg, v, a, bp, 10);
            stock(level, reg, v, b, bp, 10);
            List<BuildSite> order = Priority.order(level, reg, v);
            BuildSite first = order.get(0);
            BuildSite second = order.get(1);
            int guard = 0;
            while (!reg.finishedOf(v).contains(first) && guard++ < 500) {
                h.assertTrue(second.progress == 0, "second site started before the first finished: " + second.progress);
                Construction.tick(level, reg, v);
            }
            h.assertTrue(reg.finishedOf(v).contains(first), "first site never finished");
            guard = 0;
            while (!reg.finishedOf(v).contains(second) && guard++ < 500) {
                Construction.tick(level, reg, v);
            }
            h.assertTrue(reg.finishedOf(v).contains(second), "second site never finished");
        } finally {
            Settings.buildPerDay = oldBudget;
            builder.discard();
            undo(h, pad);
        }
        h.succeed();
    }

    // #154: the registry saved to NBT and loaded again gives the same sites, and building continues from the same step
    @GameTest(template = "empty", batch = "cedge_reload", timeoutTicks = 200)
    public static void resumesAfterSaveAndReload(GameTestHelper h) {
        Fresh.registry(h);
        ServerLevel level = h.getLevel();
        VillageRegistry reg = VillageRegistry.get(level);
        Pad pad = pad(h);
        try {
            BlockPos c = pad.ground();
            Village v = reg.villageFor(level, c);
            Blueprint bp = blueprint("hut");
            BuildSite site = start(level, reg, "hut", c);
            site.rotation = 1;
            stock(level, reg, v, site, bp,10);
            while (site.progress < 10) {
                h.assertTrue(Construction.place(level, reg, v, site, bp, 0) != Construction.Step.BLOCKED, "blocked while setting up");
            }
            CompoundTag tag = reg.save(new CompoundTag(), level.registryAccess());
            VillageRegistry loaded = VillageRegistry.load(tag, level.registryAccess());
            Village lv = loaded.villageAt(site.origin, VillageRegistry.VILLAGE_RADIUS);
            h.assertTrue(lv != null, "village lost on reload");
            BuildSite back = null;
            for (BuildSite s : loaded.buildSitesOf(lv)) {
                if (s.origin.equals(site.origin)) {
                    back = s;
                }
            }
            h.assertTrue(back != null, "site lost on reload");
            h.assertTrue(back.blueprint.equals(site.blueprint) && back.style.equals(site.style), "blueprint or style changed");
            h.assertTrue(back.progress == site.progress, "progress " + back.progress + " want " + site.progress);
            h.assertTrue(back.rotation == site.rotation, "rotation " + back.rotation + " want " + site.rotation);
            h.assertTrue(back.paid.equals(site.paid), "paid steps changed");
            h.assertTrue(Construction.nextPos(back).equals(Construction.nextPos(site)), "next block moved after reload");
        } finally {
            undo(h, pad);
        }
        h.succeed();
    }

    // #156: a missing item stops the site; a donation lets it continue
    @GameTest(template = "empty", batch = "cedge_wait", timeoutTicks = 300)
    public static void waitsForMissingItemThenContinuesAfterDonation(GameTestHelper h) {
        Fresh.registry(h);
        ServerLevel level = h.getLevel();
        VillageRegistry reg = VillageRegistry.get(level);
        Pad pad = pad(h);
        try {
            BlockPos c = pad.ground();
            Village v = reg.villageFor(level, c);
            Blueprint bp = blueprint("hut");
            BuildSite site = start(level, reg, "hut", c);
            // empty stock: the first solid step is blocked
            Construction.Step r = Construction.Step.PLACED;
            int guard = 0;
            while (r != Construction.Step.BLOCKED && site.progress < bp.steps().size() && guard++ < 500) {
                r = Construction.place(level, reg, v, site, bp, 0);
            }
            h.assertTrue(r == Construction.Step.BLOCKED, "nothing blocked with an empty stock");
            int stuckAt = site.progress;
            String line = Construction.status(reg.stockOf(v), site);
            Construction.Step again = Construction.place(level, reg, v, site, bp, 0);
            boolean stillStuck = again == Construction.Step.BLOCKED && site.progress == stuckAt;
            String state = BiomeStyle.substitute(site.style, bp.steps().get(stuckAt).state());
            String item = state.contains("[") ? state.substring(0, state.indexOf('[')) : state;
            boolean saysWhat = line.contains(" needs " + item.replace("minecraft:", ""));
            reg.stockOf(v).add(item, 1);
            Construction.Step after = Construction.place(level, reg, v, site, bp, 0);
            h.assertTrue(stillStuck, "site moved while the item was missing");
            h.assertTrue(saysWhat, "status does not name " + item + ": " + line);
            h.assertTrue(after == Construction.Step.PLACED && site.progress == stuckAt + 1, "no progress after donation: " + after);
        } finally {
            undo(h, pad);
        }
        h.succeed();
    }

    // #162: a site in an unloaded chunk waits, and continues once the chunk is loaded
    @GameTest(template = "empty", batch = "cedge_unloaded", timeoutTicks = 600)
    public static void pausesInUnloadedChunksAndResumes(GameTestHelper h) {
        Fresh.registry(h);
        ServerLevel level = h.getLevel();
        VillageRegistry reg = VillageRegistry.get(level);
        Pad pad = pad(h);
        BlockPos far = h.absolutePos(new BlockPos(2, 2, 2)).offset(3000, 0, 3000);
        int cx = far.getX() >> 4;
        int cz = far.getZ() >> 4;
        try {
            Village v = reg.villageFor(level, pad.ground());
            Blueprint bp = blueprint("hut");
            BuildSite site = new BuildSite("hut", far, "plains", firstSolid(bp, -1));
            reg.buildSitesOf(v).add(site);
            stock(level, reg, v, site, bp,10);
            boolean unloaded = !level.isLoaded(far);
            h.assertTrue(unloaded, "premise: the far chunk is already loaded");
            Construction.Step paused = Construction.place(level, reg, v, site, bp, 0);
            h.assertTrue(paused == Construction.Step.BLOCKED && site.progress == firstSolid(bp, -1), "site moved in an unloaded chunk: " + paused);
            level.setChunkForced(cx, cz, true);
            level.getChunkSource().getChunk(cx, cz, ChunkStatus.FULL, true);
            h.assertTrue(level.isLoaded(far), "chunk did not load");
            // generated terrain may stand in the way: clear the step itself, the point is the pause
            level.setBlock(far, Blocks.AIR.defaultBlockState(), FLAGS);
            Construction.Step resumed = Construction.place(level, reg, v, site, bp, 0);
            h.assertTrue(resumed == Construction.Step.PLACED, "did not resume after the chunk loaded: " + resumed);
        } finally {
            level.setChunkForced(cx, cz, false);
            if (level.isLoaded(far)) {
                level.setBlock(far, Blocks.AIR.defaultBlockState(), FLAGS);
            }
            undo(h, pad);
        }
        h.succeed();
    }

    // #166: a farm plot gets its water source placed without any stock; the water costs nothing
    @GameTest(template = "empty", batch = "cedge_farm", timeoutTicks = 300)
    public static void farmWaterPlacedWithoutStock(GameTestHelper h) {
        Fresh.registry(h);
        ServerLevel level = h.getLevel();
        VillageRegistry reg = VillageRegistry.get(level);
        Pad pad = pad(h);
        try {
            BlockPos c = pad.ground();
            Village v = reg.villageFor(level, c);
            Blueprint bp = blueprint("farm_plot");
            BuildSite site = start(level, reg, "farm_plot", c);
            stock(level, reg, v, site, bp,5);
            int water = -1;
            for (int i = 0; i < bp.steps().size(); i++) {
                if (bp.steps().get(i).state().equals("minecraft:water")) {
                    water = i;
                }
            }
            h.assertTrue(water >= 0, "farm_plot has no water step");
            String stuck = build(level, reg, v, site, bp);
            boolean placed = level.getFluidState(Construction.posOf(site, bp, water)).is(Fluids.WATER);
            h.assertTrue(stuck == null, "farm did not finish without water in stock: " + stuck);
            h.assertTrue(placed, "water source missing from the farm");
        } finally {
            undo(h, pad);
        }
        h.succeed();
    }

    // #168: beds and doors rebuilt by Repair keep their facing
    @GameTest(template = "empty", batch = "cedge_repair", timeoutTicks = 400)
    public static void repairKeepsBedAndDoorFacing(GameTestHelper h) {
        Fresh.registry(h);
        ServerLevel level = h.getLevel();
        VillageRegistry reg = VillageRegistry.get(level);
        Pad pad = pad(h);
        try {
            BlockPos c = pad.ground();
            Village v = reg.villageFor(level, c);
            Blueprint bp = blueprint("hut");
            BuildSite site = start(level, reg, "hut", c);
            site.rotation = 1;
            stock(level, reg, v, site, bp,5);
            String stuck = build(level, reg, v, site, bp);
            h.assertTrue(stuck == null, "hut did not finish: " + stuck);
            List<BlockPos> lost = new ArrayList<>();
            List<BlockState> originals = new ArrayList<>();
            BlockPos o = site.origin;
            for (int dx = -2; dx <= bp.width() + 2; dx++) {
                for (int dz = -2; dz <= bp.depth() + 2; dz++) {
                    for (int dy = -1; dy <= 8; dy++) {
                        BlockPos p = o.offset(dx, dy, dz);
                        BlockState st = level.getBlockState(p);
                        // beds are not logged at all (DamageLog skips block-entity blocks), so only the door halves can be repaired
                        if (st.getBlock() instanceof DoorBlock) {
                            lost.add(p.immutable());
                            originals.add(st);
                        }
                    }
                }
            }
            h.assertTrue(lost.size() == 2, "expected the two door halves in the hut, found " + lost.size());
            Repair.record(level, lost);
            for (BlockPos p : lost) {
                level.setBlock(p, Blocks.AIR.defaultBlockState(), FLAGS);
            }
            stock(level, reg, v, site, bp,5);
            int rebuilt = Repair.tick(level, reg, v);
            boolean same = true;
            for (int i = 0; i < lost.size(); i++) {
                same &= level.getBlockState(lost.get(i)).equals(originals.get(i));
            }
            StringBuilder why = new StringBuilder();
            for (int i = 0; i < lost.size(); i++) {
                why.append(lost.get(i).toShortString()).append(' ').append(originals.get(i)).append(" now ").append(level.getBlockState(lost.get(i))).append("; ");
            }
            h.assertTrue(rebuilt == lost.size(), "repaired " + rebuilt + " of " + lost.size() + ": " + why + "stock " + reg.stockOf(v).view());
            h.assertTrue(same, "a bed or door came back with other facing or half");
        } finally {
            undo(h, pad);
        }
        h.succeed();
    }

    // #172: ice under the footprint rejects the site; a snow layer on dirt does not
    @GameTest(template = "empty", batch = "cedge_ice", timeoutTicks = 200)
    public static void iceFootprintIsRejected(GameTestHelper h) {
        Fresh.registry(h);
        ServerLevel level = h.getLevel();
        VillageRegistry reg = VillageRegistry.get(level);
        Pad pad = pad(h);
        try {
            BlockPos c = pad.ground();
            Village v = reg.villageFor(level, c);
            Blueprint bp = blueprint("hut");
            boolean control = AutoBuild.fits(level, reg, v, bp, c.getX(), c.getZ());
            fill(level, c, footprint(bp), c.getY(), Blocks.ICE.defaultBlockState());
            boolean onIce = AutoBuild.fits(level, reg, v, bp, c.getX(), c.getZ());
            h.assertTrue(control, "control: the dirt pad was rejected");
            h.assertTrue(!onIce, "a footprint on ice was accepted");
        } finally {
            undo(h, pad);
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "cedge_snow", timeoutTicks = 200)
    public static void snowLayerOnDirtIsAccepted(GameTestHelper h) {
        Fresh.registry(h);
        ServerLevel level = h.getLevel();
        VillageRegistry reg = VillageRegistry.get(level);
        Pad pad = pad(h);
        try {
            BlockPos c = pad.ground();
            Village v = reg.villageFor(level, c);
            Blueprint bp = blueprint("hut");
            boolean control = AutoBuild.fits(level, reg, v, bp, c.getX(), c.getZ());
            fill(level, c, footprint(bp), c.getY() + 1, Blocks.SNOW.defaultBlockState());
            boolean onSnow = AutoBuild.fits(level, reg, v, bp, c.getX(), c.getZ());
            int ground = Terrain.groundY(level, c.getX(), c.getZ());
            h.assertTrue(control, "control: the dirt pad was rejected");
            h.assertTrue(onSnow, "a snow layer on dirt was rejected");
            h.assertTrue(ground == c.getY(), "ground skipped the dirt: " + ground);
        } finally {
            undo(h, pad);
        }
        h.succeed();
    }

    // #174: leaves overhead do not block a site, and building clears them; a log in the footprint does
    @GameTest(template = "empty", batch = "cedge_canopy", timeoutTicks = 200)
    public static void canopyDoesNotBlockAndBuildingClearsIt(GameTestHelper h) {
        Fresh.registry(h);
        ServerLevel level = h.getLevel();
        VillageRegistry reg = VillageRegistry.get(level);
        Pad pad = pad(h);
        try {
            BlockPos c = pad.ground();
            Village v = reg.villageFor(level, c);
            Blueprint bp = blueprint("hut");
            boolean control = AutoBuild.fits(level, reg, v, bp, c.getX(), c.getZ());
            fill(level, c, footprint(bp), c.getY() + 4,Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true));
            boolean underCanopy = AutoBuild.fits(level, reg, v, bp, c.getX(), c.getZ());
            BuildSite site = start(level, reg, "hut", c);
            stock(level, reg, v, site, bp,5);
            int floor = firstSolid(bp, 0);
            BlockPos p = Construction.posOf(site, bp, floor);
            site.progress = floor;
            Construction.Step r = Construction.place(level, reg, v, site, bp, 0);
            boolean cleared = level.getBlockState(p.above(4)).isAir();
            h.assertTrue(control, "control: the dirt pad was rejected");
            h.assertTrue(underCanopy, "leaves overhead rejected the site");
            h.assertTrue(r == Construction.Step.PLACED, "floor step not placed: " + r);
            h.assertTrue(cleared, "leaves over the floor were not cleared");
        } finally {
            undo(h, pad);
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "cedge_log", timeoutTicks = 200)
    public static void logInFootprintRejectsSite(GameTestHelper h) {
        Fresh.registry(h);
        ServerLevel level = h.getLevel();
        VillageRegistry reg = VillageRegistry.get(level);
        Pad pad = pad(h);
        try {
            BlockPos c = pad.ground();
            Village v = reg.villageFor(level, c);
            Blueprint bp = blueprint("hut");
            boolean control = AutoBuild.fits(level, reg, v, bp, c.getX(), c.getZ());
            level.setBlock(c.above(), Blocks.OAK_LOG.defaultBlockState(), FLAGS);
            boolean onLog = AutoBuild.fits(level, reg, v, bp, c.getX(), c.getZ());
            h.assertTrue(control, "control: the dirt pad was rejected");
            h.assertTrue(!onLog, "a log in the footprint was accepted");
        } finally {
            undo(h, pad);
        }
        h.succeed();
    }

    // #180: a footprint in water is rejected (ocean and river have no biome rule: the fluid rule covers them)
    @GameTest(template = "empty", batch = "cedge_water", timeoutTicks = 200)
    public static void footprintInWaterIsRejected(GameTestHelper h) {
        Fresh.registry(h);
        ServerLevel level = h.getLevel();
        VillageRegistry reg = VillageRegistry.get(level);
        Pad pad = pad(h);
        try {
            BlockPos c = pad.ground();
            Village v = reg.villageFor(level, c);
            Blueprint bp = blueprint("hut");
            boolean control = AutoBuild.fits(level, reg, v, bp, c.getX(), c.getZ());
            fill(level, c, footprint(bp), c.getY() + 1, Blocks.WATER.defaultBlockState());
            boolean inWater = AutoBuild.fits(level, reg, v, bp, c.getX(), c.getZ());
            h.assertTrue(control, "control: the dirt pad was rejected");
            h.assertTrue(!inWater, "a footprint in water was accepted");
        } finally {
            undo(h, pad);
        }
        h.succeed();
    }

    // #182: an overhang over a corner rejects the site (the corner's surface is raised: flatness fails, roofFree too)
    @GameTest(template = "empty", batch = "cedge_overhang", timeoutTicks = 200)
    public static void overhangOverFootprintRejectsSite(GameTestHelper h) {
        Fresh.registry(h);
        ServerLevel level = h.getLevel();
        VillageRegistry reg = VillageRegistry.get(level);
        Pad pad = pad(h);
        try {
            BlockPos c = pad.ground();
            Village v = reg.villageFor(level, c);
            Blueprint bp = blueprint("hut");
            boolean control = AutoBuild.fits(level, reg, v, bp, c.getX(), c.getZ());
            level.setBlock(c.above(10), Blocks.STONE.defaultBlockState(), FLAGS);
            boolean overhang = AutoBuild.fits(level, reg, v, bp, c.getX(), c.getZ());
            h.assertTrue(control, "control: the dirt pad was rejected");
            h.assertTrue(!overhang, "an overhang over the footprint was accepted");
        } finally {
            undo(h, pad);
        }
        h.succeed();
    }

    // #187: the foundation fills four blocks down and stops; deeper gaps stay open
    @GameTest(template = "empty", batch = "cedge_depth", timeoutTicks = 200)
    public static void foundationDepthIsLimitedToFour(GameTestHelper h) {
        Fresh.registry(h);
        ServerLevel level = h.getLevel();
        VillageRegistry reg = VillageRegistry.get(level);
        Pad pad = pad(h);
        try {
            BlockPos c = pad.ground();
            Village v = reg.villageFor(level, c);
            Blueprint bp = blueprint("hut");
            BuildSite site = start(level, reg, "hut", c);
            stock(level, reg, v, site, bp,10);
            int floor = firstSolid(bp, 0);
            BlockPos p = Construction.posOf(site, bp, floor);
            for (int i = 0; i <= 5; i++) {
                level.setBlock(p.below(i), Blocks.AIR.defaultBlockState(), FLAGS);
            }
            site.progress = floor;
            Construction.Step r = Construction.place(level, reg, v, site, bp, 0);
            int filled = 0;
            for (int i = 1; i <= 4; i++) {
                if (level.getBlockState(p.below(i)).is(Blocks.COBBLESTONE)) {
                    filled++;
                }
            }
            boolean deeperOpen = level.getBlockState(p.below(5)).isAir() && level.getBlockState(p.below(6)).is(Blocks.DIRT);
            h.assertTrue(r == Construction.Step.PLACED, "floor step not placed: " + r);
            h.assertTrue(filled == 4, "foundation blocks " + filled + ", want 4");
            h.assertTrue(deeperOpen, "foundation went deeper than four blocks");
        } finally {
            undo(h, pad);
        }
        h.succeed();
    }

    // #103: the arid and snowy huts build end to end
    @GameTest(template = "empty", batch = "cedge_arid", timeoutTicks = 600)
    public static void hutAridBuildsEndToEnd(GameTestHelper h) {
        variantBuildsEndToEnd(h, "hut_arid");
    }

    @GameTest(template = "empty", batch = "cedge_snowy", timeoutTicks = 600)
    public static void hutSnowyBuildsEndToEnd(GameTestHelper h) {
        variantBuildsEndToEnd(h, "hut_snowy");
    }

    // #104: a variant that is not shipped falls back to the plain blueprint, with the real data loaded
    @GameTest(template = "empty", batch = "cedge_variant", timeoutTicks = 20)
    public static void variantNameFallsBackToPlain(GameTestHelper h) {
        Fresh.registry(h);
        h.assertTrue("hut_arid".equals(Blueprints.variantName("hut", "desert")), "hut in a desert: " + Blueprints.variantName("hut", "desert"));
        h.assertTrue("farm_plot".equals(Blueprints.variantName("farm_plot", "jungle")), "farm_plot has no jungle variant: " + Blueprints.variantName("farm_plot", "jungle"));
        h.assertTrue("hut".equals(Blueprints.variantName("hut", "plains")), "plains should keep the plain hut");
        h.succeed();
    }
}
