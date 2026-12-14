package io.github.gustathecreator.villagersoverhaul.board;

import io.github.gustathecreator.villagersoverhaul.village.VillageRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** The Town Hall board: a wooden task board. Right-click opens the village screen; a chest placed on its side is the village storage. */
public class TownHallBoardBlock extends Block {
    public TownHallBoardBlock(Properties properties) {
        super(properties);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        if (level instanceof ServerLevel sl) {
            var reg = VillageRegistry.get(sl);
            reg.registerBoard(reg.villageFor(sl, pos), pos);
        }
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level instanceof ServerLevel sl) {
            var reg = VillageRegistry.get(sl);
            var village = reg.villageFor(sl, pos);
            reg.registerBoard(village, pos);
            player.openMenu(new SimpleMenuProvider((id, inv, p) -> BoardMenu.open(id, inv, sl, reg, village, pos),
                    Component.literal(village.name() + " — Town Hall")));
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
