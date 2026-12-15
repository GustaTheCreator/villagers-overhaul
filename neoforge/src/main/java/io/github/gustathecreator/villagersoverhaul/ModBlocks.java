package io.github.gustathecreator.villagersoverhaul;

import io.github.gustathecreator.villagersoverhaul.board.BoardMenu;
import io.github.gustathecreator.villagersoverhaul.board.BoardMenus;
import io.github.gustathecreator.villagersoverhaul.board.TownHallBoardBlock;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Blocks and items the mod adds. */
final class ModBlocks {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Constants.MOD_ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Constants.MOD_ID);

    static final DeferredBlock<TownHallBoardBlock> TOWN_HALL_BOARD = BLOCKS.register("town_hall_board",
            () -> new TownHallBoardBlock(BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(2.0f).sound(SoundType.WOOD).ignitedByLava()));
    static final DeferredItem<BlockItem> TOWN_HALL_BOARD_ITEM = ITEMS.registerSimpleBlockItem("town_hall_board", TOWN_HALL_BOARD);

    /** One marker block (and item) per location type: market_marker, park_marker, ... */
    static final java.util.Map<String, DeferredItem<BlockItem>> MARKER_ITEMS = new java.util.LinkedHashMap<>();

    static {
        for (String type : io.github.gustathecreator.villagersoverhaul.location.Location.TYPES) {
            var block = BLOCKS.register(type + "_marker",
                    () -> new io.github.gustathecreator.villagersoverhaul.location.LocationMarkerBlock(type, BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(1.0f).sound(SoundType.WOOD)));
            MARKER_ITEMS.put(type, ITEMS.registerSimpleBlockItem(type + "_marker", block));
        }
    }

    private static final DeferredRegister<net.minecraft.world.inventory.MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, Constants.MOD_ID);
    static {
        MENUS.register("town_hall_board", () -> BoardMenus.type = net.neoforged.neoforge.common.extensions.IMenuTypeExtension.create((id, inv, buf) -> new BoardMenu(id, inv)));
    }

    private ModBlocks() {}

    static void register(IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
        MENUS.register(bus);
        bus.addListener((net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent e) -> {
            if (e.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
                e.accept(TOWN_HALL_BOARD_ITEM);
                MARKER_ITEMS.values().forEach(e::accept);
            }
        });
    }
}
