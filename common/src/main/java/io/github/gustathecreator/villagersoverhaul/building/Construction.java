package io.github.gustathecreator.villagersoverhaul.building;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.github.gustathecreator.villagersoverhaul.Settings;
import io.github.gustathecreator.villagersoverhaul.board.BoardStock;
import io.github.gustathecreator.villagersoverhaul.village.Village;
import io.github.gustathecreator.villagersoverhaul.village.VillageRegistry;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;

/**
 * Staged building: each Minecraft day a village with at least one adult villager places up to
 * {@code buildPerDay} blocks of its sites, paying one item per block from the village stock.
 * It stops (and waits) when the stock lacks the next item. Floors get a cobblestone foundation on uneven ground.
 */
public final class Construction {
    private static final int FOUNDATION_DEPTH = 4;

    private Construction() {}

    /** Starts a site with its corner at x,z on the local surface. Returns null for an unknown blueprint. */
    public static BuildSite start(ServerLevel level, VillageRegistry reg, String blueprint, int x, int z) {
        Blueprint bp = Blueprints.get(blueprint);
        if (bp == null) {
            return null;
        }
        int cx = x + bp.width() / 2;
        int cz = z + bp.depth() / 2;
        BlockPos origin = new BlockPos(x, Terrain.surface(level, cx, cz), z);
        String style = styleAt(level, bp, x, z);
        BuildSite site = new BuildSite(blueprint, origin, style, 0);
        BlockPos road = roadTarget(level, reg.villageFor(level, origin), cx, cz);
        site.rotation = SiteFinder.quarterTurns(road.getX() - cx, road.getZ() - cz);
        var list = reg.buildSitesOf(reg.villageFor(level, origin));
        list.add(site);
        list.sort(java.util.Comparator.comparingInt(o -> Priority.rank(o.blueprint))); // stable: beds, food, then the rest
        reg.setDirty();
        return site;
    }

    private static final int ROAD_SCAN = 20;

    /** Nearest dirt path block within ROAD_SCAN of x,z (loaded chunks only); the village centre when there is none. */
    static BlockPos roadTarget(ServerLevel level, Village village, int x, int z) {
        BlockPos best = village.center();
        long bestD = Long.MAX_VALUE;
        for (int dx = -ROAD_SCAN; dx <= ROAD_SCAN; dx++) {
            for (int dz = -ROAD_SCAN; dz <= ROAD_SCAN; dz++) {
                int px = x + dx;
                int pz = z + dz;
                long d = (long) dx * dx + (long) dz * dz;
                if (d >= bestD || !level.hasChunkAt(new BlockPos(px, 0, pz))) {
                    continue;
                }
                BlockPos top = new BlockPos(px, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, px, pz) - 1, pz);
                if (level.getBlockState(top).is(Blocks.DIRT_PATH)) {
                    best = top;
                    bestD = d;
                }
            }
        }
        return best;
    }

    /** Biome path (plains, taiga...) at the centre of a footprint; picks the wood. */
    static String styleAt(ServerLevel level, Blueprint bp, int x, int z) {
        int cx = x + bp.width() / 2;
        int cz = z + bp.depth() / 2;
        return level.getBiome(new BlockPos(cx, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, cx, cz), cz)).unwrapKey().map(k -> k.location().getPath()).orElse("plains");
    }

    /** Board lines for a site: "hut 45%" and, when stuck, "hut needs spruce_planks". */
    public static String status(ServerLevel level, io.github.gustathecreator.villagersoverhaul.village.VillageStock stock, BuildSite site) {
        String line = status(stock, site);
        String blocker = blocker(level, site);
        return blocker == null ? line : line + " blocked by " + blocker;
    }

    public static String status(io.github.gustathecreator.villagersoverhaul.village.VillageStock stock, BuildSite site) {
        Blueprint bp = Blueprints.get(site.blueprint);
        if (bp == null) {
            return site.blueprint;
        }
        int total = bp.steps().size();
        String line = site.blueprint + " " + (total == 0 ? 100 : site.progress * 100 / total) + "%";
        if (site.progress < total) {
            String st = BiomeStyle.substitute(site.style, bp.steps().get(site.progress).state());
            if (!st.contains("part=head") && !st.contains("half=upper") && !st.equals("minecraft:air")) {
                int i = st.indexOf('[');
                String id = i < 0 ? st : st.substring(0, i);
                if (stock.count(id) < 1) {
                    line += " needs " + id.replace("minecraft:", "");
                }
            }
        }
        return line;
    }

    /** Free pieces: air, fluids, items-less blocks, and the second half of beds and doors. */
    public static boolean free(BlockState s) {
        return s.isAir() || s.getBlock().asItem() == net.minecraft.world.item.Items.AIR
                || (s.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF) && s.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF) == DoubleBlockHalf.UPPER)
                || (s.hasProperty(BlockStateProperties.BED_PART) && s.getValue(BlockStateProperties.BED_PART) == BedPart.HEAD);
    }

    /** What one step of a site did. */
    public enum Step { PLACED, SKIPPED, BLOCKED }

    /** Instant build, used by catch-up and tests: places up to {@code buildPerDay} blocks. Returns how many were placed. */
    public static int tick(ServerLevel level, VillageRegistry reg, Village village) {
        var sites = reg.buildSitesOf(village);
        int budget = Settings.buildPerDay;
        if (sites.isEmpty() || budget <= 0 || !hasBuilder(level, reg, village)) {
            return 0;
        }
        int placed = 0;
        var done = new java.util.ArrayList<BuildSite>();
        for (BuildSite site : Priority.order(level, reg, village)) {
            Blueprint bp = Blueprints.get(site.blueprint);
            if (bp == null) {
                done.add(site);
                continue;
            }
            while (budget > 0 && site.progress < bp.steps().size()) {
                Step r = place(level, reg, village, site, bp, placed);
                if (r == Step.BLOCKED) {
                    break;
                }
                if (r == Step.PLACED) {
                    budget--;
                    placed++;
                }
            }
            if (site.progress >= bp.steps().size()) {
                done.add(site);
                reg.addBuilt(village, site.blueprint);
                reg.finishedOf(village).add(site);
            }
            if (budget <= 0) {
                break;
            }
        }
        if (placed > 0 || !done.isEmpty()) {
            sites.removeAll(done);
            reg.setDirty();
        }
        return placed;
    }

    /** True when the village has at least one adult villager. */
    public static boolean hasBuilder(ServerLevel level, VillageRegistry reg, Village village) {
        int r = VillageRegistry.VILLAGE_RADIUS;
        return !level.getEntitiesOfClass(Villager.class, new AABB(village.center()).inflate(r, level.getHeight(), r),
                v -> !v.isBaby() && !v.isRemoved() && reg.villageAt(v.blockPosition(), r) == village).isEmpty();
    }

    /** The world position of the site's next block, or null when the site is finished or its blueprint is gone. */
    public static BlockPos nextPos(BuildSite site) {
        Blueprint bp = Blueprints.get(site.blueprint);
        if (bp == null || site.progress >= bp.steps().size()) {
            return null;
        }
        return posOf(site, bp, site.progress);
    }

    /** The world position of step {@code i} of a site. */
    public static BlockPos posOf(BuildSite site, Blueprint bp, int i) {
        Blueprint.Step step = bp.steps().get(i);
        int[] off = SiteFinder.rotate(step.dx(), step.dz(), bp.width(), bp.depth(), site.rotation);
        return site.origin.offset(off[0], step.dy(), off[1]);
    }

    /** The block state a step places for this site: biome style and rotation applied. */
    public static BlockState stateOf(ServerLevel level, BuildSite site, Blueprint.Step step) {
        String text = BiomeStyle.substitute(site.style, step.state());
        BlockState state;
        try {
            state = BlockStateParser.parseForBlock(level.registryAccess().lookupOrThrow(Registries.BLOCK), text, false).blockState();
        } catch (CommandSyntaxException e) {
            state = Blocks.AIR.defaultBlockState();
        }
        return state.rotate(net.minecraft.world.level.block.Rotation.values()[site.rotation & 3]);
    }

    /** Marks a finished site as built. Returns true when the site was complete. */
    public static boolean finish(VillageRegistry reg, Village village, BuildSite site) {
        Blueprint bp = Blueprints.get(site.blueprint);
        if (bp != null && site.progress < bp.steps().size()) {
            return false;
        }
        reg.buildSitesOf(village).remove(site);
        if (bp != null) {
            reg.addBuilt(village, site.blueprint);
            reg.finishedOf(village).add(site);
        }
        reg.setDirty();
        return true;
    }

    /** Does the next step of a site: places a block (PLACED), moves past one that is already right (SKIPPED), or waits for material or a loaded chunk (BLOCKED). */
    public static Step place(ServerLevel level, VillageRegistry reg, Village village, BuildSite site, Blueprint bp, int effectIndex) {
        Blueprint.Step step = bp.steps().get(site.progress);
        BlockState state = stateOf(level, site, step);
        BlockPos pos = nextPos(site);
        if (!level.isLoaded(pos)) {
            return Step.BLOCKED;
        }
        BlockState cur = level.getBlockState(pos);
        if (cur == state) {
            site.progress++;
            return Step.SKIPPED;
        }
        if (isObstacle(cur, state)) {
            return Step.BLOCKED; // a log, a rock or another building is in the way: reported by blocker()
        }
        if (step.dy() == 0 && Settings.levelTerrain) {
            clearAbove(level, pos);
        }
        boolean paid = !free(state);
        if (paid && !BoardStock.take(level, reg, village, BuiltInRegistries.ITEM.getKey(state.getBlock().asItem()).toString(), 1)) {
            return Step.BLOCKED; // out of material: wait for the stock to be refilled
        }
        if (step.dy() == 0 && !state.isAir()) {
            foundation(level, reg, village, pos.below());
        }
        boolean twoPart = state.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF) || state.hasProperty(BlockStateProperties.BED_PART);
        level.setBlock(pos, state, twoPart ? 18 : 3); // two-part blocks must not be shape-updated before their other half exists
        io.github.gustathecreator.villagersoverhaul.village.Repair.effect(level, pos, state, effectIndex);
        if (paid) {
            site.paid.set(site.progress);
        }
        site.progress++;
        return Step.PLACED;
    }

    /** True when the block already at a step's position may not be overwritten: not clearable, not natural ground to cut, not the same block. */
    private static boolean isObstacle(BlockState cur, BlockState wanted) {
        if (cur.is(wanted.getBlock()) || Terrain.clearable(cur)) {
            return false;
        }
        return !(Settings.levelTerrain && Terrain.natural(cur));
    }

    /** Name of the block stopping a site's next step, or null when nothing does. */
    public static String blocker(ServerLevel level, BuildSite site) {
        Blueprint bp = Blueprints.get(site.blueprint);
        BlockPos pos = nextPos(site);
        if (bp == null || pos == null || !level.isLoaded(pos)) {
            return null;
        }
        BlockState cur = level.getBlockState(pos);
        return isObstacle(cur, stateOf(level, site, bp.steps().get(site.progress))) ? BuiltInRegistries.BLOCK.getKey(cur.getBlock()).getPath() : null;
    }

    /** Cuts natural ground and plants out of the column above a floor block so the building has headroom. */
    private static void clearAbove(ServerLevel level, BlockPos floor) {
        for (int i = 1; i <= 8; i++) {
            BlockPos p = floor.above(i);
            BlockState s = level.getBlockState(p);
            if (!s.isAir() && (Terrain.clearable(s) || Terrain.natural(s))) {
                level.setBlock(p, Blocks.AIR.defaultBlockState(), 3);
            }
        }
    }

    /** Fills air or fluid under a floor block with cobblestone, a few blocks down, while the stock lasts. */
    private static void foundation(ServerLevel level, VillageRegistry reg, Village village, BlockPos from) {
        for (int i = 0; i < FOUNDATION_DEPTH; i++) {
            BlockPos p = from.below(i);
            BlockState cur = level.getBlockState(p);
            if (!(cur.isAir() || cur.canBeReplaced() || !cur.getFluidState().isEmpty())) {
                return;
            }
            if (!BoardStock.take(level, reg, village, "minecraft:cobblestone", 1)) {
                return;
            }
            level.setBlock(p, Blocks.COBBLESTONE.defaultBlockState(), 3);
        }
    }
}
