package io.github.gustathecreator.villagersoverhaul.gametest;

import io.github.gustathecreator.villagersoverhaul.Constants;
import io.github.gustathecreator.villagersoverhaul.board.BoardMenu;
import io.github.gustathecreator.villagersoverhaul.village.VillageRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Edge cases of the board donation slot. Shares the real registry with neighbouring tests, so needs are computed, and every test cleans up its stock, board and villagers. */
@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public class DonationEdgeGameTests {

    private static VillageRegistry reg;
    private static io.github.gustathecreator.villagersoverhaul.village.Village village;

    /** Food the village still wants, as the board computes it. */
    private static int foodNeed(GameTestHelper h) {
        var stats = io.github.gustathecreator.villagersoverhaul.village.VillageStats.compute(h.getLevel(), village);
        var stock = io.github.gustathecreator.villagersoverhaul.board.BoardStock.view(h.getLevel(), reg, village);
        return Math.max(0, stats.population() * io.github.gustathecreator.villagersoverhaul.village.VillageNeeds.FOOD_PER_VILLAGER
            - io.github.gustathecreator.villagersoverhaul.village.VillageNeeds.food(stock));
    }

    private static void cleanup(GameTestHelper h) {
        var stock = reg.stockOf(village);
        for (var e : new java.util.ArrayList<>(stock.view().entrySet())) {
            stock.take(e.getKey(), e.getValue());
        }
        h.setBlock(new BlockPos(2, 2, 2), net.minecraft.world.level.block.Blocks.AIR);
        h.killAllEntities();
    }

    private static BoardMenu menu(GameTestHelper h, net.minecraft.server.level.ServerPlayer p, int villagers, int bread) {
        var level = h.getLevel();
        reg = VillageRegistry.get(level);
        for (int i = 0; i < villagers; i++) {
            h.spawnWithNoFreeWill(EntityType.VILLAGER, 1, 2, 1 + i);
        }
        BlockPos board = new BlockPos(2, 2, 2);
        h.setBlock(board, BuiltInRegistries.BLOCK.get(ResourceLocation.parse("villagers_overhaul:town_hall_board")));
        village = reg.villageFor(level, h.absolutePos(board));
        reg.registerBoard(village, h.absolutePos(board));
        if (bread > 0) {
            reg.stockOf(village).add("minecraft:bread", bread);
        }
        return BoardMenu.open(1, p.getInventory(), level, reg, village, h.absolutePos(board));
    }

    private static ItemStack donate(BoardMenu m, net.minecraft.server.level.ServerPlayer p, ItemStack s) {
        m.setCarried(s);
        m.clicked(BoardMenu.DONATE_SLOT, 0, ClickType.PICKUP, p);
        return m.getCarried();
    }

    @GameTest(template = "empty", batch = "donate1", timeoutTicks = 100)
    public static void surplusStaysInTheSlot(GameTestHelper h) {
        Fresh.registry(h);
        var p = h.makeMockServerPlayerInLevel();
        var m = menu(h, p, 2, 0);
        int need = foodNeed(h);
        h.assertTrue(need > 0 && need < 64, "setup: need " + need);
        var left = donate(m, p, new ItemStack(Items.BREAD, 64));
        // vanilla moves the whole cursor stack into the slot; the surplus waits there and returns on close
        int inSlot = m.slots.get(BoardMenu.DONATE_SLOT).getItem().getCount();
        h.assertTrue(left.getCount() + inSlot == 64 - need, "surplus lost: cursor " + left.getCount() + " slot " + inSlot);
        h.assertTrue(foodNeed(h) == 0, "need not filled");
        cleanup(h);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "donate2", timeoutTicks = 100)
    public static void anyFoodTypeFillsTheFoodNeed(GameTestHelper h) {
        Fresh.registry(h);
        var p = h.makeMockServerPlayerInLevel();
        var m = menu(h, p, 2, 0);
        int need = foodNeed(h);
        var left = donate(m, p, new ItemStack(Items.BEETROOT, need));
        h.assertTrue(left.isEmpty() && foodNeed(h) == 0, "beetroot not taken as food: " + left);
        cleanup(h);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "donate3", timeoutTicks = 100)
    public static void fullNeedRefusesMore(GameTestHelper h) {
        Fresh.registry(h);
        var p = h.makeMockServerPlayerInLevel();
        var m = menu(h, p, 2, 0);
        reg.stockOf(village).add("minecraft:bread", foodNeed(h));
        h.assertTrue(foodNeed(h) == 0, "setup: still needs food");
        m = BoardMenu.open(2, p.getInventory(), h.getLevel(), reg, village, h.absolutePos(new BlockPos(2, 2, 2)));
        var left = donate(m, p, new ItemStack(Items.BREAD, 5));
        h.assertTrue(left.getCount() == 5, "accepted bread beyond the need: " + left.getCount());
        cleanup(h);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "donate4", timeoutTicks = 100)
    public static void nonNeededItemsAreRefused(GameTestHelper h) {
        Fresh.registry(h);
        var p = h.makeMockServerPlayerInLevel();
        var m = menu(h, p, 2, 0);
        for (ItemStack s : new ItemStack[] {new ItemStack(Items.DIAMOND, 3), new ItemStack(Items.DIRT, 64), new ItemStack(Items.DIAMOND_SWORD)}) {
            var left = donate(m, p, s.copy());
            h.assertTrue(left.getCount() == s.getCount(), "accepted " + s);
            m.setCarried(ItemStack.EMPTY);
        }
        cleanup(h);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "donate5", timeoutTicks = 100)
    public static void closingGivesBackWhatIsLeft(GameTestHelper h) {
        Fresh.registry(h);
        var p = h.makeMockServerPlayerInLevel();
        var m = menu(h, p, 2, 0);
        int need = foodNeed(h);
        m.quickMoveStack(p, BoardMenu.INVENTORY_SLOT); // empty slot: must not crash
        p.getInventory().setItem(0, new ItemStack(Items.BREAD, 20));
        m.broadcastChanges();
        m.clicked(BoardMenu.INVENTORY_SLOT + 27, 0, ClickType.QUICK_MOVE, p); // hotbar slot 0
        m.removed(p);
        int total = 0;
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            if (p.getInventory().getItem(i).is(Items.BREAD)) {
                total += p.getInventory().getItem(i).getCount();
            }
        }
        h.assertTrue(total == 20 - need, "expected " + (20 - need) + " bread back, got " + total);
        cleanup(h);
        h.succeed();
    }
}
