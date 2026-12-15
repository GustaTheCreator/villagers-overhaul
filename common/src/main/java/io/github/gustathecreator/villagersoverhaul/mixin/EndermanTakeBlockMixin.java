package io.github.gustathecreator.villagersoverhaul.mixin;

import io.github.gustathecreator.villagersoverhaul.village.Repair;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Logs a block an enderman picks up inside a village, so it can be rebuilt. */
@Mixin(targets = "net.minecraft.world.entity.monster.EnderMan$EndermanTakeBlockGoal")
public abstract class EndermanTakeBlockMixin {
    @Redirect(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;removeBlock(Lnet/minecraft/core/BlockPos;Z)Z"))
    private boolean villagersoverhaul$logPickup(Level level, BlockPos pos, boolean move) {
        if (level instanceof ServerLevel server) {
            Repair.record(server, List.of(pos.immutable()));
        }
        return level.removeBlock(pos, move);
    }
}
