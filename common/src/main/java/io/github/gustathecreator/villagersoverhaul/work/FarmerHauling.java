package io.github.gustathecreator.villagersoverhaul.work;

import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.entity.ai.behavior.BlockPosTracker;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.HopperBlockEntity;

/** Farmers carry surplus crops to the nearest barrel or chest ("the barn") instead of hoarding them. */
final class FarmerHauling {
    private static final Set<Item> CROPS = Set.of(Items.WHEAT, Items.CARROT, Items.POTATO, Items.BEETROOT);
    private static final int KEEP = 4; // per crop type, vanilla villagers need some to share and breed
    private static final int MIN_SURPLUS = 4;
    private static final int SEARCH_RADIUS = 12;
    private static final double DEPOSIT_RANGE_SQR = 2.5 * 2.5;

    private FarmerHauling() {}

    static void update(Villager v, ServerLevel level) {
        if (surplus(v) < MIN_SURPLUS) {
            return;
        }
        // ponytail: brute-force cube scan, only while carrying a surplus; use a POI/registry of barns if it shows in profiles
        BlockPos barn = nearestContainer(level, v.blockPosition());
        if (barn == null) {
            return;
        }
        if (barn.distToCenterSqr(v.position()) <= DEPOSIT_RANGE_SQR) {
            deposit(v, level, barn);
        } else {
            v.getBrain().setMemory(MemoryModuleType.WALK_TARGET, new WalkTarget(new BlockPosTracker(barn), 0.5f, 1));
        }
    }

    private static int surplus(Villager v) {
        int total = 0;
        for (Item crop : CROPS) {
            total += Math.max(0, v.getInventory().countItem(crop) - KEEP);
        }
        return total;
    }

    private static BlockPos nearestContainer(ServerLevel level, BlockPos origin) {
        BlockPos best = null;
        double bestDist = Double.MAX_VALUE;
        for (BlockPos p : BlockPos.betweenClosed(origin.offset(-SEARCH_RADIUS, -3, -SEARCH_RADIUS), origin.offset(SEARCH_RADIUS, 3, SEARCH_RADIUS))) {
            var state = level.getBlockState(p);
            if ((state.is(Blocks.BARREL) || state.is(Blocks.CHEST)) && p.distSqr(origin) < bestDist) {
                bestDist = p.distSqr(origin);
                best = p.immutable();
            }
        }
        return best;
    }

    private static void deposit(Villager v, ServerLevel level, BlockPos barn) {
        if (!(level.getBlockEntity(barn) instanceof Container container)) {
            return;
        }
        var inv = v.getInventory();
        for (Item crop : CROPS) {
            int give = inv.countItem(crop) - KEEP;
            if (give <= 0) {
                continue;
            }
            ItemStack taken = inv.removeItemType(crop, give);
            ItemStack left = HopperBlockEntity.addItem(null, container, taken, null);
            if (!left.isEmpty()) {
                inv.addItem(left); // barn full: take it back
            }
        }
    }
}
