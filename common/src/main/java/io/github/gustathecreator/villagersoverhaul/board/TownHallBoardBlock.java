package io.github.gustathecreator.villagersoverhaul.board;

import io.github.gustathecreator.villagersoverhaul.village.VillageRegistry;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.level.BlockGetter;

/**
 * The Town Hall board: a thin wooden panel, 3 wide and 2 tall, made of six parts. The part under the player's crosshair is
 * the bottom centre. Right-click any part opens the village screen; a chest next to any part is the village storage.
 */
public class TownHallBoardBlock extends Block {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    /** 0 = left, 1 = centre, 2 = right, as seen from the front. */
    public static final IntegerProperty PART_X = IntegerProperty.create("part_x", 0, 2);
    /** 0 = bottom, 1 = top. */
    public static final IntegerProperty PART_Y = IntegerProperty.create("part_y", 0, 1);

    private static final VoxelShape NORTH = Block.box(0, 0, 13, 16, 16, 16);
    private static final VoxelShape SOUTH = Block.box(0, 0, 0, 16, 16, 3);
    private static final VoxelShape EAST = Block.box(0, 0, 0, 3, 16, 16);
    private static final VoxelShape WEST = Block.box(13, 0, 0, 16, 16, 16);

    public TownHallBoardBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(PART_X, 1).setValue(PART_Y, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, PART_X, PART_Y);
    }

    /** Position of the part (px, py) when the bottom centre is at {@code centre}. */
    private static BlockPos partPos(BlockPos centre, Direction facing, int px, int py) {
        return centre.relative(facing.getClockWise(), 1 - px).above(py);
    }

    /** The bottom centre of the board this part belongs to. */
    public static BlockPos centre(BlockState state, BlockPos pos) {
        Direction f = state.getValue(FACING);
        return pos.relative(f.getClockWise(), state.getValue(PART_X) - 1).below(state.getValue(PART_Y));
    }

    /** All six positions of the board this part belongs to. */
    public static List<BlockPos> parts(BlockState state, BlockPos pos) {
        BlockPos c = centre(state, pos);
        Direction f = state.getValue(FACING);
        var out = new ArrayList<BlockPos>(6);
        for (int px = 0; px < 3; px++) {
            for (int py = 0; py < 2; py++) {
                out.add(partPos(c, f, px, py));
            }
        }
        return out;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        Direction facing = ctx.getHorizontalDirection().getOpposite();
        BlockPos c = ctx.getClickedPos();
        for (int px = 0; px < 3; px++) {
            for (int py = 0; py < 2; py++) {
                BlockPos p = partPos(c, facing, px, py);
                if (!ctx.getLevel().getBlockState(p).canBeReplaced(ctx) || p.getY() >= ctx.getLevel().getMaxBuildHeight()) {
                    return null;
                }
            }
        }
        return defaultBlockState().setValue(FACING, facing);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        Direction f = state.getValue(FACING);
        for (int px = 0; px < 3; px++) {
            for (int py = 0; py < 2; py++) {
                if (px != 1 || py != 0) {
                    level.setBlock(partPos(pos, f, px, py), state.setValue(PART_X, px).setValue(PART_Y, py), 3);
                }
            }
        }
        if (level instanceof ServerLevel sl) {
            var reg = VillageRegistry.get(sl);
            reg.registerBoard(reg.villageFor(sl, pos), pos);
        }
    }

    /** Breaking one part removes the rest (the loot table of the broken part drops the board once). */
    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock())) {
            for (BlockPos p : parts(state, pos)) {
                if (!p.equals(pos) && level.getBlockState(p).is(this)) {
                    level.setBlock(p, Blocks.AIR.defaultBlockState(), 35);
                }
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return switch (state.getValue(FACING)) {
            case SOUTH -> SOUTH;
            case EAST -> EAST;
            case WEST -> WEST;
            default -> NORTH;
        };
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level instanceof ServerLevel sl) {
            BlockPos board = centre(state, pos);
            var reg = VillageRegistry.get(sl);
            var village = reg.villageFor(sl, board);
            reg.registerBoard(village, board);
            player.openMenu(new SimpleMenuProvider((id, inv, p) -> BoardMenu.open(id, inv, sl, reg, village, board),
                    Component.literal(village.name() + " — Town Hall")));
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
