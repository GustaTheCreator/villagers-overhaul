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
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.RegisterCommandsEvent e) ->
                e.getDispatcher().register(net.minecraft.commands.Commands.literal("villagers")
                        .then(net.minecraft.commands.Commands.literal("date").executes(ctx -> {
                            var d = io.github.gustathecreator.villagersoverhaul.calendar.Calendar.at(ctx.getSource().getLevel().getDayTime(),
                                    Settings.daysPerWeek, Settings.daysPerMonth, Settings.monthsPerYear);
                            ctx.getSource().sendSuccess(() -> net.minecraft.network.chat.Component.literal(d.toString()), false);
                            return 1;
                        }))
                        .then(net.minecraft.commands.Commands.literal("village").executes(ctx -> {
                            var src = ctx.getSource();
                            var level = src.getLevel();
                            var v = io.github.gustathecreator.villagersoverhaul.village.VillageRegistry.get(level)
                                    .villageAt(net.minecraft.core.BlockPos.containing(src.getPosition()),
                                            io.github.gustathecreator.villagersoverhaul.village.VillageRegistry.VILLAGE_RADIUS);
                            if (v == null) {
                                src.sendFailure(net.minecraft.network.chat.Component.literal("No village here"));
                                return 0;
                            }
                            src.sendSuccess(() -> net.minecraft.network.chat.Component.literal(v.name()), false);
                            var stats = io.github.gustathecreator.villagersoverhaul.village.VillageStats.compute(level, v);
                            var stock = io.github.gustathecreator.villagersoverhaul.village.VillageRegistry.get(level).stockOf(v);
                            for (String line : stats.lines()) {
                                src.sendSuccess(() -> net.minecraft.network.chat.Component.literal(line), false);
                            }
                            src.sendSuccess(() -> net.minecraft.network.chat.Component.literal("Stock: " + stock.view()), false);
                            var needs = io.github.gustathecreator.villagersoverhaul.village.VillageNeeds.of(stats, stock);
                            src.sendSuccess(() -> net.minecraft.network.chat.Component.literal("Needs: " + (needs.isEmpty() ? "none" : needs)), false);
                            return 1;
                        }))
                        .then(net.minecraft.commands.Commands.literal("donate").executes(ctx -> {
                            // stand-in for the Town Hall board: hands the held stack to the village stock
                            var src = ctx.getSource();
                            var player = src.getPlayerOrException();
                            var level = src.getLevel();
                            var reg = io.github.gustathecreator.villagersoverhaul.village.VillageRegistry.get(level);
                            var v = reg.villageAt(player.blockPosition(), io.github.gustathecreator.villagersoverhaul.village.VillageRegistry.VILLAGE_RADIUS);
                            var held = player.getMainHandItem();
                            if (v == null || held.isEmpty()) {
                                src.sendFailure(net.minecraft.network.chat.Component.literal(v == null ? "No village here" : "Hold an item"));
                                return 0;
                            }
                            reg.stockOf(v).add(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(held.getItem()).toString(), held.getCount());
                            int n = held.getCount();
                            held.setCount(0);
                            src.sendSuccess(() -> net.minecraft.network.chat.Component.literal("Donated " + n + " to " + v.name()), false);
                            return 1;
                        }))));
        NeoForge.EVENT_BUS.addListener((EntityJoinLevelEvent e) -> {
            if (e.getEntity() instanceof Villager villager) {
                VillagerNaming.ensureNamed(villager);
            }
        });
    }
}
