package io.github.gustathecreator.villagersoverhaul.board;

import io.github.gustathecreator.villagersoverhaul.Settings;
import io.github.gustathecreator.villagersoverhaul.building.AutoBuild;
import io.github.gustathecreator.villagersoverhaul.building.BuildSite;
import io.github.gustathecreator.villagersoverhaul.building.Blueprints;
import io.github.gustathecreator.villagersoverhaul.building.Construction;
import io.github.gustathecreator.villagersoverhaul.building.Priority;
import io.github.gustathecreator.villagersoverhaul.calendar.Calendar;
import io.github.gustathecreator.villagersoverhaul.routine.DailyRoutine;
import io.github.gustathecreator.villagersoverhaul.village.Pricing;
import io.github.gustathecreator.villagersoverhaul.village.Village;
import io.github.gustathecreator.villagersoverhaul.village.VillageNeeds;
import io.github.gustathecreator.villagersoverhaul.village.VillageRegistry;
import io.github.gustathecreator.villagersoverhaul.village.VillageStats;
import io.github.gustathecreator.villagersoverhaul.village.VillageStock;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;

/**
 * The Town Hall board screen. Left: six stat lines. Right: up to six needed items and one donation slot below them.
 * Everything the client shows travels as slots: the needed items are display slots, the texts are named paper stacks in
 * slots that sit off screen, so no packet code is needed in any loader. A stack put into the donation slot is donated at once.
 */
public final class BoardMenu extends AbstractContainerMenu {
    public static final int NEEDS = 6;
    public static final int STATS = 6;
    public static final int DONATE_SLOT = 0;
    public static final int NEED_SLOT = 1;
    public static final int LABEL_SLOT = NEED_SLOT + NEEDS;
    public static final int STAT_SLOT = LABEL_SLOT + NEEDS;
    public static final int INVENTORY_SLOT = STAT_SLOT + STATS;
    /** Slot position of the donation slot and of need i (two columns, three rows), relative to the screen. */
    public static final int DONATE_X = 180;
    public static final int DONATE_Y = 88;
    private static final int OFFSCREEN = -10000;
    private static final int REFRESH_TICKS = 20;

    private final Container donate = new SimpleContainer(1);
    private final Container needs = new SimpleContainer(NEEDS);
    private final Container texts = new SimpleContainer(NEEDS + STATS);
    private final ServerLevel level;
    private final VillageRegistry reg;
    private final Village village;
    private final BlockPos board;
    private int ticks;
    private List<VillageNeeds.ItemNeed> allNeeds = List.of();

    public static int needX(int i) {
        return 137 + (i % 2) * 58;
    }

    public static int needY(int i) {
        return 26 + (i / 2) * 18;
    }

    /** Client side: contents arrive from the server. */
    public BoardMenu(int id, Inventory inv) {
        this(id, inv, null, null, null, null);
    }

    private BoardMenu(int id, Inventory inv, ServerLevel level, VillageRegistry reg, Village village, BlockPos board) {
        super(BoardMenus.type, id);
        this.level = level;
        this.reg = reg;
        this.village = village;
        this.board = board;
        addSlot(new Slot(donate, 0, DONATE_X, DONATE_Y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return BoardMenu.this.level == null || BoardMenu.this.accepted(stack) > 0; // the client cannot know the needs: the server decides
            }

            @Override
            public void setChanged() {
                super.setChanged();
                BoardMenu.this.donateNow();
            }
        });
        for (int i = 0; i < NEEDS; i++) {
            addSlot(new DisplaySlot(needs, i, needX(i), needY(i)));
        }
        for (int i = 0; i < NEEDS + STATS; i++) {
            addSlot(new DisplaySlot(texts, i, OFFSCREEN, OFFSCREEN));
        }
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inv, col + row * 9 + 9, 48 + col * 18, 108 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(inv, col, 48 + col * 18, 166));
        }
    }

    public static BoardMenu open(int id, Inventory inv, ServerLevel level, VillageRegistry reg, Village village, BlockPos board) {
        BoardMenu m = new BoardMenu(id, inv, level, reg, village, board);
        m.refresh();
        return m;
    }

    /** A slot that only shows something: nothing can be put in or taken out. */
    private static final class DisplaySlot extends Slot {
        DisplaySlot(Container c, int i, int x, int y) {
            super(c, i, x, y);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return false;
        }

        @Override
        public boolean mayPickup(Player player) {
            return false;
        }

        @Override
        public boolean allowModification(Player player) {
            return false;
        }
    }

    /** Text the screen draws: the custom name of a paper stack in a text slot. */
    public Component text(int index) {
        return slots.get(LABEL_SLOT + index).getItem().getHoverName();
    }

    public ItemStack needStack(int i) {
        return slots.get(NEED_SLOT + i).getItem();
    }

    /** How many of this item the village still needs; 0 for anything it does not need (any kind of food counts as food). */
    private int accepted(ItemStack stack) {
        String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
        if (VillageNeeds.FOOD.contains(id)) {
            id = VillageNeeds.FOOD.get(0);
        }
        for (var need : allNeeds) {
            if (need.item().equals(id)) {
                return need.amount();
            }
        }
        return 0;
    }

    /** Donates only what the village needs; the rest of the stack stays in the slot and goes back to the player. */
    private void donateNow() {
        if (level == null) {
            return;
        }
        ItemStack stack = donate.getItem(0);
        int give = Math.min(stack.getCount(), accepted(stack));
        if (!stack.isEmpty() && give > 0) {
            BoardStock.donate(level, reg, village, board, stack.split(give));
            refresh();
        }
    }

    private static ItemStack paper(Component name) {
        ItemStack s = new ItemStack(Items.PAPER);
        s.set(DataComponents.CUSTOM_NAME, name);
        return s;
    }

    private static Component tr(String key, Object... args) {
        return Component.translatable("villagers_overhaul.board." + key, args);
    }

    private void refresh() {
        VillageStats stats = VillageStats.compute(level, village);
        var stock = BoardStock.view(level, reg, village);
        var sites = reg.buildSitesOf(village);
        List<java.util.Map<String, Integer>> siteCosts = new ArrayList<>();
        for (BuildSite site : sites) {
            var bp = Blueprints.get(site.blueprint);
            if (bp != null) {
                siteCosts.add(bp.remainingCost(site.progress, site.style));
            }
        }
        var hut = Blueprints.get(AutoBuild.HOUSE);
        allNeeds = VillageNeeds.items(stats, stock, siteCosts, hut == null ? null : hut.remainingCost(0, ""), Integer.MAX_VALUE);
        var items = allNeeds.subList(0, Math.min(NEEDS, allNeeds.size()));
        for (int i = 0; i < NEEDS; i++) {
            ItemStack icon = ItemStack.EMPTY;
            ItemStack label = ItemStack.EMPTY;
            if (i < items.size()) {
                var item = BuiltInRegistries.ITEM.getOptional(ResourceLocation.parse(items.get(i).item()));
                if (item.isPresent()) {
                    icon = new ItemStack(item.get());
                    label = paper(Component.literal("x" + items.get(i).amount()));
                }
            }
            needs.setItem(i, icon);
            texts.setItem(i, label);
        }
        int food = VillageNeeds.food(stock);
        int rep = Pricing.reputation(reg.donated(village), reg.penalty(village));
        int percent = Math.max(-Pricing.MAX_DISCOUNT_PERCENT, Math.min(rep / 10, Pricing.MAX_DISCOUNT_PERCENT));
        long dayTime = level.getDayTime();
        boolean rest = Settings.restDays && DailyRoutine.isRestDay(dayTime, Settings.daysPerWeek);
        String date = Calendar.at(dayTime, Settings.daysPerWeek, Settings.daysPerMonth, Settings.monthsPerYear).toString();
        int babies = (int) level.getEntitiesOfClass(net.minecraft.world.entity.npc.Villager.class,
                new net.minecraft.world.phys.AABB(village.center()).inflate(VillageRegistry.VILLAGE_RADIUS, level.getHeight(), VillageRegistry.VILLAGE_RADIUS),
                v -> v.isBaby() && !v.isRemoved()).size();
        Component[] stat = new Component[STATS];
        stat[0] = tr("villagers", stats.population(), babies);
        stat[1] = stats.bedShortage() > 0 ? tr("beds_missing", stats.beds(), stats.bedShortage()) : tr("beds_spare", stats.beds(), stats.spareBeds());
        stat[2] = tr("food", food, food / Math.max(1, stats.population() * 2));
        stat[3] = tr("reputation", rep, (percent > 0 ? "-" : "+") + Math.abs(percent) + "%");
        stat[4] = rest ? tr("rest_day", date) : tr("today", date);
        List<String> queue = new ArrayList<>();
        for (BuildSite site : Priority.order(level, reg, village)) {
            queue.add(Construction.status(level, stock, site));
        }
        var info = BoardInfo.lines(new BoardInfo.Metrics(queue, professions(), pathBlocks(), surplus(stock, stats), BoardInfo.total(stock.view()),
                stats.population(), stats.beds(), golems(), reg.damageOf(village).size()));
        BoardInfo.Line extra = BoardInfo.current(info, level.getGameTime()); // slot 5 cycles through the extra lines
        stat[5] = tr(extra.key(), extra.args().toArray());
        for (int i = 0; i < STATS; i++) {
            texts.setItem(NEEDS + i, paper(stat[i]));
        }
    }

    /** Villagers of the village per profession (the unemployed are left out). */
    private Map<String, Integer> professions() {
        var out = new TreeMap<String, Integer>();
        int r = VillageRegistry.VILLAGE_RADIUS;
        for (Villager v : level.getEntitiesOfClass(Villager.class, new AABB(village.center()).inflate(r, level.getHeight(), r),
                u -> !u.isRemoved() && reg.villageAt(u.blockPosition(), r) == village)) {
            String name = BuiltInRegistries.VILLAGER_PROFESSION.getKey(v.getVillagerData().getProfession()).getPath();
            if (!name.equals("none")) {
                out.merge(name, 1, Integer::sum);
            }
        }
        return out;
    }

    /** Stock above what the build sites and the food of the villagers want. */
    private BoardInfo.Surplus surplus(VillageStock stock, VillageStats stats) {
        Map<String, Integer> demand = new HashMap<>();
        for (BuildSite site : reg.buildSitesOf(village)) {
            var bp = Blueprints.get(site.blueprint);
            if (bp != null) {
                bp.remainingCost(site.progress, site.style).forEach((k, v) -> demand.merge(k, v, Integer::sum));
            }
        }
        demand.merge(VillageNeeds.FOOD.get(0), stats.population() * VillageNeeds.FOOD_PER_VILLAGER, Integer::sum);
        return BoardInfo.surplus(stock.view(), demand);
    }

    private int golems() {
        int r = VillageRegistry.VILLAGE_RADIUS;
        return level.getEntitiesOfClass(IronGolem.class, new AABB(village.center()).inflate(r, level.getHeight(), r),
                g -> !g.isRemoved() && reg.villageAt(g.blockPosition(), r) == village).size();
    }

    /** Dirt path blocks within 8 blocks of the board (and 2 up or down). */
    private int pathBlocks() {
        if (board == null) {
            return 0;
        }
        int n = 0;
        for (BlockPos p : BlockPos.betweenClosed(board.offset(-8, -2, -8), board.offset(8, 2, 8))) {
            if (level.getBlockState(p).is(Blocks.DIRT_PATH)) {
                n++;
            }
        }
        return n;
    }

    @Override
    public void broadcastChanges() {
        if (level != null && ++ticks % REFRESH_TICKS == 0) {
            refresh();
        }
        super.broadcastChanges();
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (index < INVENTORY_SLOT) {
            return ItemStack.EMPTY;
        }
        Slot from = slots.get(index);
        ItemStack stack = from.getItem();
        if (stack.isEmpty()) {
            return ItemStack.EMPTY;
        }
        ItemStack copy = stack.copy();
        if (!moveItemStackTo(stack, DONATE_SLOT, DONATE_SLOT + 1, false)) {
            return ItemStack.EMPTY;
        }
        from.setChanged();
        return copy;
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        clearContainer(player, donate);
    }

    @Override
    public boolean stillValid(Player player) {
        return board == null || BoardStock.canUse(player, board);
    }
}
