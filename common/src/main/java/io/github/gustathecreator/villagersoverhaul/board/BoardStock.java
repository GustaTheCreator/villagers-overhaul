package io.github.gustathecreator.villagersoverhaul.board;

import io.github.gustathecreator.villagersoverhaul.village.Village;
import io.github.gustathecreator.villagersoverhaul.village.VillageRegistry;
import io.github.gustathecreator.villagersoverhaul.village.VillageStock;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** The village stock as the board sees it: the virtual stock plus whatever sits in the chest on the board's side. Read on demand, nothing is moved. */
public final class BoardStock {
    private BoardStock() {}

    /** The chest (or double chest) next to the board, or null. */
    public static Container sideChest(ServerLevel level, BlockPos board) {
        BlockState self = level.getBlockState(board);
        List<BlockPos> around = new ArrayList<>();
        for (BlockPos part : self.getBlock() instanceof TownHallBoardBlock ? TownHallBoardBlock.parts(self, board) : List.of(board)) {
            for (Direction d : Direction.Plane.HORIZONTAL) {
                around.add(part.relative(d));
            }
        }
        for (BlockPos p : around) {
            if (!level.isLoaded(p)) {
                continue;
            }
            BlockState state = level.getBlockState(p);
            if (state.getBlock() instanceof ChestBlock chest) {
                Container c = ChestBlock.getContainer(chest, state, level, p, true);
                if (c != null) {
                    return c;
                }
            }
        }
        return null;
    }

    /** A fresh copy: virtual stock plus the side chest of the village's registered board. */
    public static VillageStock view(ServerLevel level, VillageRegistry reg, Village village) {
        VillageStock all = VillageStock.load(reg.stockOf(village).save());
        BlockPos board = reg.boardOf(village);
        boolean standing = board != null && level.isLoaded(board) && level.getBlockState(board).getBlock() instanceof TownHallBoardBlock;
        Container chest = standing ? sideChest(level, board) : null; // a broken board no longer owns its chest
        if (chest != null) {
            for (int i = 0; i < chest.getContainerSize(); i++) {
                ItemStack s = chest.getItem(i);
                if (!s.isEmpty()) {
                    all.add(BuiltInRegistries.ITEM.getKey(s.getItem()).toString(), s.getCount());
                }
            }
        }
        return all;
    }

    /** Takes items from the village: virtual stock first, then the side chest. All or nothing. */
    public static boolean take(ServerLevel level, VillageRegistry reg, Village village, String item, int count) {
        VillageStock virtual = reg.stockOf(village);
        if (virtual.take(item, count)) {
            return true;
        }
        BlockPos board = reg.boardOf(village);
        if (board == null || !level.isLoaded(board) || !(level.getBlockState(board).getBlock() instanceof TownHallBoardBlock)) {
            return false;
        }
        Container chest = sideChest(level, board);
        if (chest == null) {
            return false;
        }
        int have = 0;
        for (int i = 0; i < chest.getContainerSize(); i++) {
            ItemStack s = chest.getItem(i);
            if (BuiltInRegistries.ITEM.getKey(s.getItem()).toString().equals(item)) {
                have += s.getCount();
            }
        }
        if (have < count) {
            return false;
        }
        int left = count;
        for (int i = 0; i < chest.getContainerSize() && left > 0; i++) {
            ItemStack s = chest.getItem(i);
            if (BuiltInRegistries.ITEM.getKey(s.getItem()).toString().equals(item)) {
                int n = Math.min(left, s.getCount());
                s.shrink(n);
                left -= n;
                chest.setChanged();
            }
        }
        return true;
    }

    /** Hands a player's stack to the village: into the side chest when there is room, the rest into the virtual stock. Returns how many items went in. */
    public static int donate(ServerLevel level, VillageRegistry reg, Village village, BlockPos board, ItemStack stack) {
        int total = stack.getCount();
        Container chest = sideChest(level, board);
        ItemStack rest = chest == null ? stack.copy() : HopperBlockEntity.addItem(null, chest, stack.copy(), null);
        if (!rest.isEmpty()) {
            reg.stockOf(village).add(BuiltInRegistries.ITEM.getKey(rest.getItem()).toString(), rest.getCount());
        }
        stack.setCount(0);
        reg.addDonation(village, total);
        return total;
    }

    public static boolean canUse(Player player, BlockPos board) {
        return player.distanceToSqr(board.getX() + 0.5, board.getY() + 0.5, board.getZ() + 0.5) <= 64;
    }
}
