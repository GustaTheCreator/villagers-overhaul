package io.github.gustathecreator.villagersoverhaul.building;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

/** What the ground under and inside a building footprint looks like. */
public final class Terrain {
    private Terrain() {}

    /** Y of the first block a building can stand on: skips leaves-free top, then snow layers, grass and flowers. */
    public static int groundY(ServerLevel level, int x, int z) {
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) - 1;
        while (y > level.getMinBuildHeight() && level.getBlockState(new BlockPos(x, y, z)).canBeReplaced()
                && level.getBlockState(new BlockPos(x, y, z)).getFluidState().isEmpty()) {
            y--;
        }
        return y;
    }

    /** First free Y above the ground: where the floor of a building at x,z goes. */
    public static int surface(ServerLevel level, int x, int z) {
        return groundY(level, x, z) + 1;
    }

    /** Natural ground that may be cut away when levelling a slope. */
    public static boolean natural(BlockState s) {
        return s.is(BlockTags.DIRT) || s.is(BlockTags.SAND) || s.is(BlockTags.BASE_STONE_OVERWORLD) || s.is(BlockTags.TERRACOTTA)
                || s.is(Blocks.SNOW_BLOCK) || s.is(Blocks.GRAVEL) || s.is(Blocks.CLAY) || s.is(Blocks.SANDSTONE) || s.is(Blocks.RED_SANDSTONE);
    }

    /** Ground a building may stand on: natural, not ice, not a liquid. */
    public static boolean buildable(BlockState ground) {
        return ground.getFluidState().isEmpty() && !ground.is(BlockTags.ICE) && natural(ground);
    }

    /** True when the block inside a footprint can simply be overwritten: air, plants, snow layers, leaves. */
    public static boolean clearable(BlockState s) {
        return s.isAir() || s.canBeReplaced() || s.is(BlockTags.LEAVES);
    }
}
