package io.github.gustathecreator.villagersoverhaul.mixin;

import io.github.gustathecreator.villagersoverhaul.village.Repair;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Fabric has no explosion event: logs the blocks an explosion is about to destroy (the NeoForge Detonate event does the same). */
@Mixin(Explosion.class)
public abstract class ExplosionMixin {
    @Shadow
    @Final
    private Level level;
    @Shadow
    @Final
    private ObjectArrayList<BlockPos> toBlow;

    @Inject(method = "finalizeExplosion", at = @At("HEAD"))
    private void villagersoverhaul$logBlocks(boolean spawnParticles, CallbackInfo ci) {
        if (level instanceof ServerLevel server) {
            Repair.record(server, toBlow);
        }
    }
}
