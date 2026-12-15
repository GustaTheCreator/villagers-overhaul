package io.github.gustathecreator.villagersoverhaul.board;

import io.github.gustathecreator.villagersoverhaul.village.Village;
import io.github.gustathecreator.villagersoverhaul.village.VillageNeeds;
import io.github.gustathecreator.villagersoverhaul.village.VillageRegistry;
import io.github.gustathecreator.villagersoverhaul.village.VillageStats;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * The Town Hall board screen: a read-only 3x9 chest menu (works with a vanilla client). Row 1 holds the
 * post-its (village facts), row 2 the needs, row 3 the stock. Shift-click an inventory item to donate it.
 */
public final class BoardMenu extends ChestMenu {
    private static final int SIZE = 27;
    private final ServerLevel level;
    private final VillageRegistry reg;
    private final Village village;
    private final BlockPos board;

    private BoardMenu(int id, Inventory inv, SimpleContainer view, ServerLevel level, VillageRegistry reg, Village village, BlockPos board) {
        super(MenuType.GENERIC_9x3, id, inv, view, 3);
        this.level = level;
        this.reg = reg;
        this.village = village;
        this.board = board;
    }

    public static BoardMenu open(int id, Inventory inv, ServerLevel level, VillageRegistry reg, Village village, BlockPos board) {
        BoardMenu m = new BoardMenu(id, inv, new SimpleContainer(SIZE), level, reg, village, board);
        m.refresh();
        return m;
    }

    private static ItemStack note(Component name, Component... lore) {
        ItemStack s = new ItemStack(Items.PAPER);
        s.set(DataComponents.CUSTOM_NAME, name);
        s.set(DataComponents.LORE, new net.minecraft.world.item.component.ItemLore(List.of(lore)));
        return s;
    }

    private void refresh() {
        Container view = getContainer();
        view.clearContent();
        VillageStats stats = VillageStats.compute(level, village);
        var stock = BoardStock.view(level, reg, village);
        var needs = VillageNeeds.of(stats, stock);
        int i = 0;
        for (String line : stats.lines()) {
            if (i < 9 && !line.startsWith("Needs")) {
                view.setItem(i++, note(Component.literal(line)));
            }
        }
        view.setItem(8, note(Component.literal(village.name())));
        int n = 9;
        for (var need : needs) {
            if (n < 18) {
                ItemStack s = note(Component.literal("Needs " + need.what() + " x" + need.amount()));
                s.setCount(1);
                view.setItem(n++, s);
            }
        }
        for (var site : reg.buildSitesOf(village)) {
            if (n < 18) {
                view.setItem(n++, note(Component.literal("Building: " + io.github.gustathecreator.villagersoverhaul.building.Construction.status(stock, site))));
            }
        }
        if (n == 9) {
            view.setItem(9, note(Component.literal("Nothing needed")));
        }
        int k = 18;
        for (var e : stock.view().entrySet()) {
            if (k >= SIZE) {
                break;
            }
            var item = BuiltInRegistries.ITEM.getOptional(ResourceLocation.parse(e.getKey()));
            if (item.isPresent()) {
                ItemStack s = new ItemStack(item.get(), Math.min(e.getValue(), 64));
                s.set(DataComponents.LORE, new net.minecraft.world.item.component.ItemLore(List.of(Component.literal("In stock: " + e.getValue()))));
                view.setItem(k++, s);
            }
        }
    }

    @Override
    public void clicked(int slot, int button, ClickType type, Player player) {
        if (type == ClickType.QUICK_MOVE && slot >= SIZE && slot < slots.size()) {
            ItemStack stack = slots.get(slot).getItem();
            if (!stack.isEmpty()) {
                BoardStock.donate(level, reg, village, board, stack);
                slots.get(slot).setChanged();
                refresh();
                broadcastChanges();
            }
            return;
        }
        if (slot < SIZE && slot >= 0 || type == ClickType.QUICK_CRAFT || type == ClickType.PICKUP_ALL) {
            return; // the top part is a display only
        }
        super.clicked(slot, button, type, player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        return BoardStock.canUse(player, board);
    }
}
