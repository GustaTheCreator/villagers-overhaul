package io.github.gustathecreator.villagersoverhaul;

import io.github.gustathecreator.villagersoverhaul.board.TownHallBoardBlock;
import io.github.gustathecreator.villagersoverhaul.building.Blueprints;
import io.github.gustathecreator.villagersoverhaul.identity.VillagerNaming;
import io.github.gustathecreator.villagersoverhaul.location.Location;
import io.github.gustathecreator.villagersoverhaul.location.LocationMarkerBlock;
import io.github.gustathecreator.villagersoverhaul.village.Harm;
import io.github.gustathecreator.villagersoverhaul.village.Pricing;
import io.github.gustathecreator.villagersoverhaul.village.VillageAnnouncer;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.resource.IdentifiableResourceReloadListener;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import io.github.gustathecreator.villagersoverhaul.board.BoardMenu;
import io.github.gustathecreator.villagersoverhaul.board.BoardMenus;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

public class VillagersOverhaulFabric implements ModInitializer {
    @Override
    public void onInitialize() {
        FabricConfig.load();
        CommonClass.init();
        List<Item> items = new ArrayList<>();
        items.add(register("town_hall_board", new TownHallBoardBlock(BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(2.0f).sound(SoundType.WOOD).ignitedByLava())));
        for (String type : Location.TYPES) {
            items.add(register(type + "_marker", new LocationMarkerBlock(type, BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(1.0f).sound(SoundType.WOOD))));
        }
        BoardMenus.type = Registry.register(BuiltInRegistries.MENU, ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "town_hall_board"),
                new net.minecraft.world.inventory.MenuType<>(BoardMenu::new, net.minecraft.world.flag.FeatureFlags.VANILLA_SET));
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.FUNCTIONAL_BLOCKS).register(entries -> items.forEach(entries::accept));

        ServerTickEvents.END_SERVER_TICK.register(server -> server.getPlayerList().getPlayers().forEach(VillageAnnouncer::update));
        CommandRegistrationCallback.EVENT.register((dispatcher, ctx, env) -> VillagerCommands.register(dispatcher));
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
            Harm.apply(entity, source.getEntity(), Pricing.HIT_PENALTY);
            return true;
        });
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> Harm.apply(entity, source.getEntity(), Pricing.KILL_PENALTY));
        ServerEntityEvents.ENTITY_LOAD.register((entity, world) -> {
            if (entity instanceof Villager villager) {
                VillagerNaming.ensureNamed(villager);
            }
        });
        ResourceManagerHelper.get(PackType.SERVER_DATA).registerReloadListener(new FabricBlueprints());
    }

    private static Item register(String name, Block block) {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, name);
        Registry.register(BuiltInRegistries.BLOCK, id, block);
        return Registry.register(BuiltInRegistries.ITEM, id, new BlockItem(block, new Item.Properties()));
    }

    /** The blueprint loader, made known to Fabric's reload ordering. */
    private static final class FabricBlueprints extends Blueprints implements IdentifiableResourceReloadListener {
        @Override
        public ResourceLocation getFabricId() {
            return ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "blueprints");
        }
    }
}
