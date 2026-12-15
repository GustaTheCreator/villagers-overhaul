package io.github.gustathecreator.villagersoverhaul.location;

import io.github.gustathecreator.villagersoverhaul.village.VillageRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** Placing one of these marks a location of its type around it; breaking it removes the location. */
public class LocationMarkerBlock extends Block {
    public static final int RADIUS = 6;
    public static final int HEIGHT = 3;

    private final String type;

    public LocationMarkerBlock(String type, Properties properties) {
        super(properties);
        this.type = type;
    }

    public static Location areaOf(String type, BlockPos pos) {
        return Location.of(type, pos.getX() - RADIUS, pos.getY(), pos.getZ() - RADIUS, pos.getX() + RADIUS, pos.getY() + HEIGHT, pos.getZ() + RADIUS);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        if (level instanceof ServerLevel sl) {
            var reg = VillageRegistry.get(sl);
            Location area = areaOf(type, pos);
            if (!reg.locations.contains(area)) {
                reg.locations.add(area);
                reg.setDirty();
            }
        }
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (level instanceof ServerLevel sl && !state.is(newState.getBlock())) {
            var reg = VillageRegistry.get(sl);
            if (reg.locations.remove(areaOf(type, pos))) {
                reg.setDirty();
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
}
