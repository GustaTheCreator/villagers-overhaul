package io.github.gustathecreator.villagersoverhaul.mixin;

import io.github.gustathecreator.villagersoverhaul.village.Repair;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Fabric has no mob-griefing event: logs the blocks the Ender Dragon flies through. */
@Mixin(EnderDragon.class)
public abstract class DragonBreakMixin {
    @Redirect(method = "checkWalls", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;removeBlock(Lnet/minecraft/core/BlockPos;Z)Z"))
    private boolean villagersoverhaul$logBreak(Level level, BlockPos pos, boolean move) {
        if (level instanceof ServerLevel server) {
            Repair.record(server, List.of(pos.immutable()));
        }
        return level.removeBlock(pos, move);
    }
}
