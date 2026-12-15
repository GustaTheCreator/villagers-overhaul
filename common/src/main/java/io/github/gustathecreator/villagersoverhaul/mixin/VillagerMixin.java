package io.github.gustathecreator.villagersoverhaul.mixin;

import io.github.gustathecreator.villagersoverhaul.village.BedAssigner;
import io.github.gustathecreator.villagersoverhaul.routine.RoutineTasks;
import io.github.gustathecreator.villagersoverhaul.village.SiteAssigner;
import io.github.gustathecreator.villagersoverhaul.village.VillageMembership;
import io.github.gustathecreator.villagersoverhaul.work.WorkTasks;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.npc.Villager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Villager.class)
public abstract class VillagerMixin {
    @Inject(method = "customServerAiStep", at = @At("TAIL"))
    private void villagersoverhaul$tick(CallbackInfo ci) {
        io.github.gustathecreator.villagersoverhaul.building.Builders.update((Villager) (Object) this);
        BedAssigner.update((Villager) (Object) this);
        SiteAssigner.update((Villager) (Object) this);
        WorkTasks.update((Villager) (Object) this);
        io.github.gustathecreator.villagersoverhaul.routine.Gatherings.update((Villager) (Object) this);
        RoutineTasks.update((Villager) (Object) this);
        io.github.gustathecreator.villagersoverhaul.routine.RestDay.update((Villager) (Object) this);
        VillageMembership.update((Villager) (Object) this);
    }

    @Inject(method = "updateSpecialPrices", at = @At("TAIL"))
    private void villagersoverhaul$prices(net.minecraft.world.entity.player.Player player, CallbackInfo ci) {
        io.github.gustathecreator.villagersoverhaul.village.Pricing.apply((Villager) (Object) this);
    }

    @Inject(method = "die", at = @At("HEAD"))
    private void villagersoverhaul$die(DamageSource source, CallbackInfo ci) {
        BedAssigner.release((Villager) (Object) this);
    }
}
