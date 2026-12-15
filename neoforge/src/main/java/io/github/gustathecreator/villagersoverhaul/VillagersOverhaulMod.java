package io.github.gustathecreator.villagersoverhaul;

import io.github.gustathecreator.villagersoverhaul.identity.VillagerNaming;
import net.minecraft.world.entity.npc.Villager;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;

@Mod(Constants.MOD_ID)
public class VillagersOverhaulMod {

    public VillagersOverhaulMod(IEventBus eventBus, net.neoforged.fml.ModContainer container) {
        ModConfig.register(eventBus, container);
        ModBlocks.register(eventBus);
        CommonClass.init();
        if (!net.neoforged.fml.loading.FMLLoader.isProduction()) { // GameTests are not in the release jar
            eventBus.addListener((net.neoforged.neoforge.event.RegisterGameTestsEvent e) -> {
                e.register(io.github.gustathecreator.villagersoverhaul.gametest.BedGameTests.class);
                e.register(io.github.gustathecreator.villagersoverhaul.gametest.RoutineGameTests.class);
            });
        }
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.tick.PlayerTickEvent.Post e) -> {
            if (e.getEntity() instanceof net.minecraft.server.level.ServerPlayer player) {
                io.github.gustathecreator.villagersoverhaul.village.VillageAnnouncer.update(player);
            }
        });
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.RegisterCommandsEvent e) -> VillagerCommands.register(e.getDispatcher()));
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.level.ExplosionEvent.Detonate e) -> {
            if (e.getLevel() instanceof net.minecraft.server.level.ServerLevel level) {
                io.github.gustathecreator.villagersoverhaul.village.Repair.record(level, e.getAffectedBlocks());
            }
        });
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent e) -> harm(e.getEntity(), e.getSource().getEntity(), io.github.gustathecreator.villagersoverhaul.village.Pricing.HIT_PENALTY));
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.living.LivingDeathEvent e) -> harm(e.getEntity(), e.getSource().getEntity(), io.github.gustathecreator.villagersoverhaul.village.Pricing.KILL_PENALTY));
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.living.LivingDestroyBlockEvent e) -> {
            if (e.getEntity().level() instanceof net.minecraft.server.level.ServerLevel level) { // zombies breaking doors, wither, dragon
                io.github.gustathecreator.villagersoverhaul.village.Repair.record(level, java.util.List.of(e.getPos()));
            }
        });
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.AddReloadListenerEvent e) -> e.addListener(new io.github.gustathecreator.villagersoverhaul.building.Blueprints()));
        NeoForge.EVENT_BUS.addListener((EntityJoinLevelEvent e) -> {
            if (e.getEntity() instanceof Villager villager) {
                VillagerNaming.ensureNamed(villager);
            }
        });
    }

    /** A player hurting or killing a villager costs the village's reputation. */
    private static void harm(net.minecraft.world.entity.LivingEntity victim, net.minecraft.world.entity.Entity attacker, int points) {
        if (victim instanceof Villager && attacker instanceof net.minecraft.server.level.ServerPlayer && victim.level() instanceof net.minecraft.server.level.ServerLevel level) {
            var reg = io.github.gustathecreator.villagersoverhaul.village.VillageRegistry.get(level);
            var village = reg.villageAt(victim.blockPosition(), io.github.gustathecreator.villagersoverhaul.village.VillageRegistry.VILLAGE_RADIUS);
            if (village != null) {
                reg.addPenalty(village, points);
            }
        }
    }
}
