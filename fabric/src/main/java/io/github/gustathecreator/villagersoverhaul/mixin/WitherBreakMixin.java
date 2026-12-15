package io.github.gustathecreator.villagersoverhaul.mixin;

import io.github.gustathecreator.villagersoverhaul.village.Repair;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Fabric has no mob-griefing event: logs the blocks the Wither breaks by ramming (its skulls are explosions, already logged). */
@Mixin(WitherBoss.class)
public abstract class WitherBreakMixin {
    @Redirect(method = "customServerAiStep", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;destroyBlock(Lnet/minecraft/core/BlockPos;ZLnet/minecraft/world/entity/Entity;)Z"))
    private boolean villagersoverhaul$logBreak(Level level, BlockPos pos, boolean drop, Entity breaker) {
        if (level instanceof ServerLevel server) {
            Repair.record(server, List.of(pos.immutable()));
        }
        return level.destroyBlock(pos, drop, breaker);
    }
}
