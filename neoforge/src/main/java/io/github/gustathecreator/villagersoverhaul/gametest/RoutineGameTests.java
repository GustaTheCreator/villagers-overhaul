package io.github.gustathecreator.villagersoverhaul.gametest;

import io.github.gustathecreator.villagersoverhaul.Constants;
import io.github.gustathecreator.villagersoverhaul.village.VillageRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Daily routine (meals) and village naming. Each test has its own batch so they run one after another. */
@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public class RoutineGameTests {

    private static Villager meal(GameTestHelper h, long dayTime) {
        h.getLevel().setDayTime(dayTime);
        return h.spawnWithNoFreeWill(EntityType.VILLAGER, 4, 2, 4);
    }

    @GameTest(template = "empty", batch = "routine1", timeoutTicks = 200)
    public static void villagerEatsBreadAtDinner(GameTestHelper h) {
        Fresh.registry(h);
        Villager v = meal(h, 11500);
        h.succeedWhen(() -> h.assertTrue(v.getMainHandItem().is(Items.BREAD), "not eating at dinner"));
    }

    @GameTest(template = "empty", batch = "routine2", timeoutTicks = 200)
    public static void villagerEatsBreadAtBreakfast(GameTestHelper h) {
        Fresh.registry(h);
        Villager v = meal(h, 500);
        h.succeedWhen(() -> h.assertTrue(v.getMainHandItem().is(Items.BREAD), "not eating at breakfast"));
    }

    @GameTest(template = "empty", batch = "routine3", timeoutTicks = 200)
    public static void villagerDoesNotEatAtNight(GameTestHelper h) {
        Fresh.registry(h);
        Villager v = meal(h, 15000);
        h.runAfterDelay(100, () -> {
            h.assertTrue(v.getMainHandItem().isEmpty(), "holding " + v.getMainHandItem() + " at night");
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "routine4", timeoutTicks = 300)
    public static void breadIsPutAwayWhenTheMealEnds(GameTestHelper h) {
        Fresh.registry(h);
        Villager v = meal(h, 11950);
        h.runAfterDelay(20, () -> h.assertTrue(v.getMainHandItem().is(Items.BREAD), "never started eating"));
        h.runAfterDelay(160, () -> {
            h.assertTrue(v.getMainHandItem().isEmpty(), "still holding " + v.getMainHandItem() + " after dinner");
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "village1", timeoutTicks = 100)
    public static void villagesAreNamedSplitByDistanceAndPersist(GameTestHelper h) {
        Fresh.registry(h);
        var level = h.getLevel();
        var reg = new VillageRegistry(); // fresh: neighbouring tests found villages close to this one in the shared registry
        BlockPos a = h.absolutePos(new BlockPos(1, 2, 1));
        var home = reg.villageFor(level, a);
        h.assertTrue(home.name() != null && !home.name().isBlank(), "village has no name");
        h.assertTrue(reg.villageFor(level, a.offset(40, 0, 0)).equals(home), "a neighbour 40 blocks away got another village");
        var far = reg.villageFor(level, a.offset(400, 0, 0));
        h.assertTrue(!far.equals(home) && !far.name().equals(home.name()), "a place 400 blocks away shares the village or its name");

        var reloaded = VillageRegistry.load(reg.save(new net.minecraft.nbt.CompoundTag(), level.registryAccess()), level.registryAccess());
        h.assertTrue(reloaded.villages.contains(home) && reloaded.villages.contains(far), "villages lost on save and load");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "village2", timeoutTicks = 500)
    public static void villagerFoundsItsVillage(GameTestHelper h) {
        Fresh.registry(h);
        Villager v = h.spawnWithNoFreeWill(EntityType.VILLAGER, 4, 2, 4);
        h.succeedWhen(() -> h.assertTrue(VillageRegistry.get(h.getLevel()).villageAt(v.blockPosition(), VillageRegistry.VILLAGE_RADIUS) != null,
                "no village near the villager"));
    }

    @GameTest(template = "empty", batch = "stats1", timeoutTicks = 600)
    public static void statsCountVillagersBedsAndHomed(GameTestHelper h) {
        Fresh.registry(h);
        var state = net.minecraft.world.level.block.Blocks.RED_BED.defaultBlockState()
                .setValue(net.minecraft.world.level.block.BedBlock.FACING, net.minecraft.core.Direction.EAST);
        var foot = new BlockPos(2, 2, 2);
        h.setBlock(foot, state.setValue(net.minecraft.world.level.block.BedBlock.PART, net.minecraft.world.level.block.state.properties.BedPart.FOOT));
        h.setBlock(foot.east(), state.setValue(net.minecraft.world.level.block.BedBlock.PART, net.minecraft.world.level.block.state.properties.BedPart.HEAD));
        Villager v = h.spawnWithNoFreeWill(EntityType.VILLAGER, 4, 2, 4);
        h.succeedWhen(() -> {
            var village = VillageRegistry.get(h.getLevel()).villageAt(v.blockPosition(), VillageRegistry.VILLAGE_RADIUS);
            h.assertTrue(village != null, "no village");
            var s = io.github.gustathecreator.villagersoverhaul.village.VillageStats.compute(h.getLevel(), village);
            h.assertTrue(s.population() >= 1 && s.beds() >= 1 && s.homed() >= 1, "stats " + s);
        });
    }

    @GameTest(template = "empty", batch = "stock1", timeoutTicks = 100)
    public static void stockPersists(GameTestHelper h) {
        Fresh.registry(h);
        var level = h.getLevel();
        var reg = new VillageRegistry();
        var v = reg.villageFor(level, h.absolutePos(new BlockPos(1, 2, 1)));
        reg.stockOf(v).add("minecraft:bread", 7);
        var back = VillageRegistry.load(reg.save(new net.minecraft.nbt.CompoundTag(), level.registryAccess()), level.registryAccess());
        h.assertTrue(back.stockOf(v).count("minecraft:bread") == 7, "stock lost on save and load");
        h.succeed();
    }

    /** Real brain (not no-free-will): vanilla MEET must walk the villager to the marked location instead of the bell. */
    @GameTest(template = "empty", batch = "gather1", timeoutTicks = 1500)
    public static void villagersGatherAtMarkedLocation(GameTestHelper h) {
        Fresh.registry(h);
        h.getLevel().setDayTime(9100);
        for (int x = -20; x < 50; x++) { // big floor: vanilla strolls around the meeting point and would walk off a small one
            for (int z = -20; z < 30; z++) {
                h.setBlock(new BlockPos(x, 1, z), net.minecraft.world.level.block.Blocks.STONE);
            }
        }
        var reg = VillageRegistry.get(h.getLevel());
        BlockPos a = h.absolutePos(new BlockPos(14, 2, 3));
        reg.locations.add(io.github.gustathecreator.villagersoverhaul.location.Location.of("park", a.getX() - 1, a.getY(), a.getZ() - 1, a.getX() + 1, a.getY(), a.getZ() + 1));
        Villager v = h.spawn(EntityType.VILLAGER, 2, 2, 3);
        h.succeedWhen(() -> h.assertTrue(v.blockPosition().distSqr(a) < 8 * 8, "villager at " + v.blockPosition() + " not near the park " + a + " meeting=" + v.getBrain().getMemory(net.minecraft.world.entity.ai.memory.MemoryModuleType.MEETING_POINT) + " activities=" + v.getBrain().getActiveActivities() + " time=" + h.getLevel().getDayTime() + " walk=" + v.getBrain().getMemory(net.minecraft.world.entity.ai.memory.MemoryModuleType.WALK_TARGET) + " navDone=" + v.getNavigation().isDone() + " home=" + v.getBrain().getMemory(net.minecraft.world.entity.ai.memory.MemoryModuleType.HOME)));
    }

    @GameTest(template = "empty", batch = "growth1", timeoutTicks = 200)
    public static void wellSuppliedVillageGrowsABaby(GameTestHelper h) {
        Fresh.registry(h);
        var level = h.getLevel();
        var bedState = net.minecraft.world.level.block.Blocks.RED_BED.defaultBlockState()
                .setValue(net.minecraft.world.level.block.BedBlock.FACING, net.minecraft.core.Direction.EAST);
        for (int z : new int[] {1, 3, 5}) {
            h.setBlock(new BlockPos(1, 2, z), bedState.setValue(net.minecraft.world.level.block.BedBlock.PART, net.minecraft.world.level.block.state.properties.BedPart.FOOT));
            h.setBlock(new BlockPos(2, 2, z), bedState.setValue(net.minecraft.world.level.block.BedBlock.PART, net.minecraft.world.level.block.state.properties.BedPart.HEAD));
        }
        Villager a = h.spawnWithNoFreeWill(EntityType.VILLAGER, 5, 2, 2);
        h.spawnWithNoFreeWill(EntityType.VILLAGER, 5, 2, 4);
        var reg = VillageRegistry.get(level);
        h.runAfterDelay(120, () -> { // let them claim beds and the village exist
            var village = reg.villageFor(level, a.blockPosition());
            reg.stockOf(village).add("minecraft:bread", 400);
            long day = level.getDayTime() / 24000;
            reg.setLastGrowth(village, day - 10);
            io.github.gustathecreator.villagersoverhaul.village.PopulationGrowth.tick(level, reg, village, day);
            long babies = level.getEntitiesOfClass(Villager.class, h.getBounds().inflate(10), Villager::isBaby).size();
            h.assertTrue(babies >= 1, "no baby grew; stats " + io.github.gustathecreator.villagersoverhaul.village.VillageStats.compute(level, village));
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "board1", timeoutTicks = 100)
    public static void boardCountsSideChestAndTakesDonations(GameTestHelper h) {
        Fresh.registry(h);
        var level = h.getLevel();
        var reg = VillageRegistry.get(level);
        h.spawnWithNoFreeWill(EntityType.VILLAGER, 1, 2, 1);
        h.spawnWithNoFreeWill(EntityType.VILLAGER, 1, 2, 4); // 2 villagers: 8 food wanted
        BlockPos board = new BlockPos(2, 2, 2);
        BlockPos chestPos = new BlockPos(3, 2, 2);
        h.setBlock(board, net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse("villagers_overhaul:town_hall_board")));
        h.setBlock(chestPos, net.minecraft.world.level.block.Blocks.CHEST);
        var chest = (net.minecraft.world.level.block.entity.ChestBlockEntity) h.getBlockEntity(chestPos);
        chest.setItem(0, new net.minecraft.world.item.ItemStack(Items.BREAD, 5));
        var village = reg.villageFor(level, h.absolutePos(board));
        reg.registerBoard(village, h.absolutePos(board));
        h.assertTrue(io.github.gustathecreator.villagersoverhaul.board.BoardStock.view(level, reg, village).count("minecraft:bread") >= 5, "chest bread not counted");

        var player = h.makeMockServerPlayerInLevel();
        player.getInventory().setItem(0, new net.minecraft.world.item.ItemStack(Items.CARROT, 9));
        var menu = io.github.gustathecreator.villagersoverhaul.board.BoardMenu.open(1, player.getInventory(), level, reg, village, h.absolutePos(board));
        int slot = -1;
        for (int i = io.github.gustathecreator.villagersoverhaul.board.BoardMenu.INVENTORY_SLOT; i < menu.slots.size(); i++) {
            if (menu.slots.get(i).getItem().is(Items.CARROT)) {
                slot = i;
            }
        }
        h.assertTrue(slot >= 0, "carrots not in menu slots");
        menu.clicked(slot, 0, net.minecraft.world.inventory.ClickType.QUICK_MOVE, player);
        // 8 food wanted, 5 bread already there: only 3 carrots are taken, the other 6 stay in the slot
        h.assertTrue(chest.countItem(Items.CARROT) == 3, "should take only what is needed: " + chest.countItem(Items.CARROT));
        h.assertTrue(menu.slots.get(io.github.gustathecreator.villagersoverhaul.board.BoardMenu.DONATE_SLOT).getItem().getCount() == 6, "the surplus must stay in the donation slot");
        // things the village does not need are refused
        player.getInventory().setItem(1, new net.minecraft.world.item.ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.parse("villagers_overhaul:town_hall_board"))));
        menu.broadcastChanges();
        int boardSlot = -1;
        for (int i = io.github.gustathecreator.villagersoverhaul.board.BoardMenu.INVENTORY_SLOT; i < menu.slots.size(); i++) {
            if (menu.slots.get(i).getItem().getItem() == player.getInventory().getItem(1).getItem()) {
                boardSlot = i;
            }
        }
        menu.clicked(boardSlot, 0, net.minecraft.world.inventory.ClickType.QUICK_MOVE, player);
        h.assertTrue(!player.getInventory().getItem(1).isEmpty(), "an unneeded item was donated");
        menu.clicked(io.github.gustathecreator.villagersoverhaul.board.BoardMenu.NEED_SLOT, 0, net.minecraft.world.inventory.ClickType.PICKUP, player);
        h.assertTrue(menu.getCarried().isEmpty(), "took something from the display");
        h.setBlock(board, net.minecraft.world.level.block.Blocks.AIR);
        h.assertTrue(io.github.gustathecreator.villagersoverhaul.board.BoardStock.view(level, reg, village).count("minecraft:bread") == reg.stockOf(village).count("minecraft:bread"), "a broken board still counts its chest");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "price1", timeoutTicks = 100)
    public static void foodCostsMoreWhileTheVillageIsShortOfFood(GameTestHelper h) {
        Fresh.registry(h);
        Villager v = h.spawnWithNoFreeWill(EntityType.VILLAGER, 4, 2, 4);
        v.setVillagerData(v.getVillagerData().setProfession(net.minecraft.world.entity.npc.VillagerProfession.FARMER).setLevel(1));
        h.runAfterDelay(60, () -> {
            // neighbouring tests share the registry and may have stocked this village: empty it
            var reg = VillageRegistry.get(h.getLevel());
            var stock = reg.stockOf(reg.villageFor(h.getLevel(), v.blockPosition()));
            new java.util.ArrayList<>(stock.view().keySet()).forEach(k -> stock.take(k, stock.count(k)));
            var player = h.makeMockServerPlayerInLevel();
            var offer = java.util.Optional.of(new net.minecraft.world.item.trading.MerchantOffer(
                    new net.minecraft.world.item.trading.ItemCost(Items.EMERALD, 1), new net.minecraft.world.item.ItemStack(Items.BREAD, 6), 16, 2, 0.05f));
            v.getOffers().add(offer.get());
            int before = offer.get().getCostA().getCount();
            v.mobInteract(player, net.minecraft.world.InteractionHand.MAIN_HAND);
            int after = offer.get().getCostA().getCount();
            h.assertTrue(after == before + 1, "bread cost " + before + " -> " + after + ", trading=" + v.isTrading());
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "catchup1", timeoutTicks = 200)
    public static void unloadedDaysAddFarmFood(GameTestHelper h) {
        Fresh.registry(h);
        var level = h.getLevel();
        Villager farmer = h.spawnWithNoFreeWill(EntityType.VILLAGER, 4, 2, 4);
        farmer.setVillagerData(farmer.getVillagerData().setProfession(net.minecraft.world.entity.npc.VillagerProfession.FARMER));
        var reg = VillageRegistry.get(level);
        h.runAfterDelay(60, () -> {
            var village = reg.villageFor(level, farmer.blockPosition());
            long day = level.getDayTime() / 24000;
            reg.setLastSeen(village, day - 4); // three whole days nobody saw it
            int before = reg.stockOf(village).count("minecraft:bread");
            io.github.gustathecreator.villagersoverhaul.village.CatchUp.apply(level, reg, village, day);
            int gained = reg.stockOf(village).count("minecraft:bread") - before;
            h.assertTrue(gained >= 3 * 8, "gained only " + gained);
            h.assertTrue(reg.lastSeen(village, day + 99) == day, "last seen not updated");
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "repair1", timeoutTicks = 200)
    public static void damageIsRebuiltFromStock(GameTestHelper h) {
        Fresh.registry(h);
        var level = h.getLevel();
        Villager v = h.spawnWithNoFreeWill(EntityType.VILLAGER, 4, 2, 4);
        var reg = VillageRegistry.get(level);
        h.runAfterDelay(40, () -> {
            var village = reg.villageFor(level, v.blockPosition());
            var stock = reg.stockOf(village);
            stock.take("minecraft:stone", stock.count("minecraft:stone"));
            var a = h.absolutePos(new net.minecraft.core.BlockPos(2, 2, 2));
            var b = h.absolutePos(new net.minecraft.core.BlockPos(3, 2, 2));
            level.setBlockAndUpdate(a, net.minecraft.world.level.block.Blocks.STONE.defaultBlockState());
            level.setBlockAndUpdate(b, net.minecraft.world.level.block.Blocks.STONE.defaultBlockState());
            io.github.gustathecreator.villagersoverhaul.village.Repair.record(level, java.util.List.of(a, b));
            level.setBlockAndUpdate(a, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
            level.setBlockAndUpdate(b, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
            h.assertTrue(io.github.gustathecreator.villagersoverhaul.village.Repair.tick(level, reg, village) == 0, "rebuilt without stock");
            stock.add("minecraft:stone", 1);
            h.assertTrue(io.github.gustathecreator.villagersoverhaul.village.Repair.tick(level, reg, village) == 1, "should rebuild one block");
            h.assertTrue(level.getBlockState(a).is(net.minecraft.world.level.block.Blocks.STONE), "block not restored");
            h.assertTrue(stock.count("minecraft:stone") == 0, "stock not paid");
            h.assertTrue(reg.damageOf(village).size() == 1, "one block should remain logged");
            reg.damageOf(village).forget(b);
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "rest1", timeoutTicks = 400)
    public static void restDayHasNoWork(GameTestHelper h) {
        Fresh.registry(h);
        var level = h.getLevel();
        long before = level.getDayTime();
        level.setDayTime(6 * 24000L + 5000); // last day of a 7-day week, mid work window
        Villager v = h.spawn(EntityType.VILLAGER, 4, 2, 4);
        v.setVillagerData(v.getVillagerData().setProfession(net.minecraft.world.entity.npc.VillagerProfession.FARMER));
        h.runAfterDelay(300, () -> {
            boolean working = v.getBrain().isActive(net.minecraft.world.entity.schedule.Activity.WORK);
            boolean swapped = v.getBrain().getSchedule() != net.minecraft.world.entity.schedule.Schedule.VILLAGER_DEFAULT;
            level.setDayTime(before);
            h.assertTrue(swapped, "rest schedule not applied");
            h.assertTrue(!working, "working on a rest day");
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "starve1", timeoutTicks = 200)
    public static void hungryVillageWithBoardLosesOneAdult(GameTestHelper h) {
        Fresh.registry(h);
        var level = h.getLevel();
        Villager a = h.spawnWithNoFreeWill(EntityType.VILLAGER, 3, 2, 4);
        Villager b = h.spawnWithNoFreeWill(EntityType.VILLAGER, 5, 2, 4);
        var reg = VillageRegistry.get(level);
        h.runAfterDelay(40, () -> {
            var village = reg.villageFor(level, a.blockPosition());
            var boardPos = h.absolutePos(new net.minecraft.core.BlockPos(1, 2, 1));
            level.setBlockAndUpdate(boardPos, net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse("villagers_overhaul:town_hall_board")).defaultBlockState());
            reg.registerBoard(village, boardPos);
            var stock = reg.stockOf(village);
            for (String f : io.github.gustathecreator.villagersoverhaul.village.VillageNeeds.FOOD) {
                stock.take(f, stock.count(f));
            }
            int old = io.github.gustathecreator.villagersoverhaul.Settings.starveDays;
            io.github.gustathecreator.villagersoverhaul.Settings.starveDays = 1;
            boolean died = io.github.gustathecreator.villagersoverhaul.village.Starvation.tick(level, reg, village);
            io.github.gustathecreator.villagersoverhaul.Settings.starveDays = old;
            level.removeBlock(boardPos, false);
            h.assertTrue(died, "nobody starved");
            h.assertTrue(a.isDeadOrDying() != b.isDeadOrDying(), "exactly one should die");
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "marker1", timeoutTicks = 100)
    public static void markerBlockAddsAndRemovesLocation(GameTestHelper h) {
        Fresh.registry(h);
        var level = h.getLevel();
        var reg = VillageRegistry.get(level);
        var pos = h.absolutePos(new net.minecraft.core.BlockPos(2, 2, 2));
        var block = net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse("villagers_overhaul:market_marker"));
        level.setBlockAndUpdate(pos, block.defaultBlockState());
        block.setPlacedBy(level, pos, block.defaultBlockState(), null, net.minecraft.world.item.ItemStack.EMPTY);
        var area = io.github.gustathecreator.villagersoverhaul.location.LocationMarkerBlock.areaOf("market", pos);
        h.assertTrue(reg.locations.contains(area), "location not added");
        level.removeBlock(pos, false);
        h.assertTrue(!reg.locations.contains(area), "location not removed");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "build2", timeoutTicks = 200)
    public static void buildStopsWhenStockRunsOutAndResumes(GameTestHelper h) {
        Fresh.registry(h);
        var level = h.getLevel();
        Villager v = h.spawnWithNoFreeWill(EntityType.VILLAGER, 1, 2, 1);
        var reg = VillageRegistry.get(level);
        h.runAfterDelay(40, () -> {
            var village = reg.villageFor(level, v.blockPosition());
            var stock = reg.stockOf(village);
            int old = io.github.gustathecreator.villagersoverhaul.Settings.buildPerDay;
            io.github.gustathecreator.villagersoverhaul.Settings.buildPerDay = 1000;
            var at = h.absolutePos(new net.minecraft.core.BlockPos(2, 2, 2));
            var site = io.github.gustathecreator.villagersoverhaul.building.Construction.start(level, reg, "hut", at.getX(), at.getZ());
            h.assertTrue(site != null, "hut blueprint not loaded");
            var bp = io.github.gustathecreator.villagersoverhaul.building.Blueprints.get("hut");
            for (String id : new String[] {"oak_planks", "acacia_planks", "spruce_planks", "cobblestone", "birch_planks", "jungle_planks", "mangrove_planks"}) {
                stock.add("minecraft:" + id, 3); // enough for a few blocks only
            }
            io.github.gustathecreator.villagersoverhaul.building.Construction.tick(level, reg, village);
            int first = site.progress;
            h.assertTrue(first > 0 && first < bp.steps().size(), "should stop part-way: " + first + "/" + bp.steps().size());
            io.github.gustathecreator.villagersoverhaul.building.Construction.tick(level, reg, village);
            h.assertTrue(site.progress == first, "progress moved without stock");
            for (String id : new String[] {"oak_planks", "acacia_planks", "spruce_planks", "cobblestone", "birch_planks", "jungle_planks", "mangrove_planks"}) {
                stock.add("minecraft:" + id, 200);
            }
            for (String id : new String[] {"oak_log", "glass_pane", "oak_door", "red_bed", "acacia_log", "acacia_door", "spruce_log", "spruce_door", "jungle_log", "jungle_door", "birch_log", "birch_door", "mangrove_log", "mangrove_door"}) {
                stock.add("minecraft:" + id, 20);
            }
            io.github.gustathecreator.villagersoverhaul.building.Construction.tick(level, reg, village);
            io.github.gustathecreator.villagersoverhaul.Settings.buildPerDay = old;
            h.assertTrue(site.progress == bp.steps().size(), "did not resume: " + site.progress + "/" + bp.steps().size());
            for (var e : new java.util.ArrayList<>(stock.view().entrySet())) { // the village is shared with other tests
                stock.take(e.getKey(), e.getValue());
            }
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "build3", timeoutTicks = 400)
    public static void villagerWalksAndBuildsBlockByBlock(GameTestHelper h) {
        Fresh.registry(h);
        var level = h.getLevel();
        Villager v = h.spawnWithNoFreeWill(EntityType.VILLAGER, 1, 2, 1);
        var reg = VillageRegistry.get(level);
        h.runAfterDelay(20, () -> {
            var village = reg.villageFor(level, v.blockPosition());
            var stock = reg.stockOf(village);
            int old = io.github.gustathecreator.villagersoverhaul.Settings.buildPerDay;
            io.github.gustathecreator.villagersoverhaul.Settings.buildPerDay = 1000;
            io.github.gustathecreator.villagersoverhaul.Settings.walkingBuilders = true;
            long oldTime = level.getDayTime();
            level.setDayTime(3000); // working hours
            var at = h.absolutePos(new net.minecraft.core.BlockPos(2, 2, 2));
            var site = io.github.gustathecreator.villagersoverhaul.building.Construction.start(level, reg, "hut", at.getX(), at.getZ());
            h.assertTrue(site != null, "hut blueprint not loaded");
            for (String id : new String[] {"oak_planks", "acacia_planks", "spruce_planks", "cobblestone", "birch_planks", "jungle_planks", "mangrove_planks"}) {
                stock.add("minecraft:" + id, 200);
            }
            for (String id : new String[] {"oak_log", "glass_pane", "oak_door", "red_bed", "acacia_log", "acacia_door", "spruce_log", "spruce_door", "jungle_log", "jungle_door", "birch_log", "birch_door", "mangrove_log", "mangrove_door"}) {
                stock.add("minecraft:" + id, 20);
            }
            io.github.gustathecreator.villagersoverhaul.building.Builders.daily(level, reg, village);
            h.assertTrue(site.progress == 0, "built at once instead of by a villager");
            var next = io.github.gustathecreator.villagersoverhaul.building.Construction.nextPos(site);
            v.teleportTo(next.getX() + 2, next.getY(), next.getZ() + 2); // the test world has no walkable surface: skip the walk
            h.runAfterDelay(150, () -> {
                int mid = site.progress;
                io.github.gustathecreator.villagersoverhaul.Settings.buildPerDay = old;
                level.setDayTime(oldTime);
                h.assertTrue(mid > 0, "the villager placed nothing");
                for (var e : new java.util.ArrayList<>(stock.view().entrySet())) { // the village is shared with other tests
                    stock.take(e.getKey(), e.getValue());
                }
                reg.buildSitesOf(village).clear();
                h.succeed();
            });
        });
    }

    @GameTest(template = "empty", batch = "build1", timeoutTicks = 200)
    public static void villageBuildsHutFromStock(GameTestHelper h) {
        Fresh.registry(h);
        var level = h.getLevel();
        Villager v = h.spawnWithNoFreeWill(EntityType.VILLAGER, 1, 2, 1);
        var reg = VillageRegistry.get(level);
        h.runAfterDelay(40, () -> {
            var village = reg.villageFor(level, v.blockPosition());
            var stock = reg.stockOf(village);
            int old = io.github.gustathecreator.villagersoverhaul.Settings.buildPerDay;
            io.github.gustathecreator.villagersoverhaul.Settings.buildPerDay = 1000;
            var at = h.absolutePos(new net.minecraft.core.BlockPos(2, 2, 2));
            var site = io.github.gustathecreator.villagersoverhaul.building.Construction.start(level, reg, "hut", at.getX(), at.getZ());
            h.assertTrue(site != null, "hut blueprint not loaded");
            int placed = io.github.gustathecreator.villagersoverhaul.building.Construction.tick(level, reg, village);
            h.assertTrue(placed == 0, "built without material");
            String status = io.github.gustathecreator.villagersoverhaul.building.Construction.status(stock, site);
            h.assertTrue(status.startsWith("hut 0%") && status.contains("needs"), "status: " + status);
            for (String id : new String[] {"oak_planks", "acacia_planks", "spruce_planks", "cobblestone"}) {
                stock.add("minecraft:" + id, 200);
            }
            for (String id : new String[] {"oak_log", "glass_pane", "oak_door", "red_bed", "acacia_log", "acacia_door", "spruce_log", "spruce_door", "jungle_log", "jungle_door", "birch_log", "birch_door", "mangrove_log", "mangrove_door", "birch_planks", "jungle_planks", "mangrove_planks"}) {
                stock.add("minecraft:" + id, 20);
            }
            io.github.gustathecreator.villagersoverhaul.building.Construction.tick(level, reg, village);
            io.github.gustathecreator.villagersoverhaul.Settings.buildPerDay = old;
            var bp = io.github.gustathecreator.villagersoverhaul.building.Blueprints.get("hut");
            h.assertTrue(site.progress == bp.steps().size() && reg.buildSitesOf(village).isEmpty(), "site not finished: " + site.progress + "/" + bp.steps().size());
            int[] bedAt = io.github.gustathecreator.villagersoverhaul.building.SiteFinder.rotate(2, 3, bp.width(), bp.depth(), site.rotation);
            int[] doorAt = io.github.gustathecreator.villagersoverhaul.building.SiteFinder.rotate(2, 4, bp.width(), bp.depth(), site.rotation);
            boolean bed = level.getBlockState(site.origin.offset(bedAt[0], 1, bedAt[1])).is(net.minecraft.tags.BlockTags.BEDS);
            h.assertTrue(bed, "no bed built");
            h.assertTrue(level.getBlockState(site.origin.offset(doorAt[0], 1, doorAt[1])).is(net.minecraft.tags.BlockTags.DOORS), "no door built");
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "auto1", timeoutTicks = 200)
    public static void bedShortStartsHutOnlyWithStockAndBoard(GameTestHelper h) {
        Fresh.registry(h);
        var level = h.getLevel();
        Villager v = h.spawnWithNoFreeWill(EntityType.VILLAGER, 1, 2, 1);
        var reg = VillageRegistry.get(level);
        h.runAfterDelay(40, () -> {
            var village = reg.villageFor(level, v.blockPosition());
            var boardPos = h.absolutePos(new net.minecraft.core.BlockPos(3, 2, 3));
            level.setBlockAndUpdate(boardPos, net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse("villagers_overhaul:town_hall_board")).defaultBlockState());
            reg.registerBoard(village, boardPos);
            h.assertTrue(io.github.gustathecreator.villagersoverhaul.building.AutoBuild.tick(level, reg, village, new io.github.gustathecreator.villagersoverhaul.village.VillageStats(2, 0, 0)) == null, "started without stock");
            var stock = reg.stockOf(village);
            for (String id : new String[] {"oak_planks", "acacia_planks", "spruce_planks", "birch_planks", "jungle_planks", "mangrove_planks", "oak_log", "acacia_log", "spruce_log", "birch_log", "jungle_log", "mangrove_log", "glass_pane", "oak_door", "acacia_door", "spruce_door", "birch_door", "jungle_door", "mangrove_door", "red_bed"}) {
                stock.add("minecraft:" + id, 200);
            }
            var site = io.github.gustathecreator.villagersoverhaul.building.AutoBuild.tick(level, reg, village, new io.github.gustathecreator.villagersoverhaul.village.VillageStats(2, 0, 0));
            level.removeBlock(boardPos, false);
            h.assertTrue(site != null, "no hut started");
            h.assertTrue(reg.buildSitesOf(village).size() == 1, "site not registered");
            reg.buildSitesOf(village).clear();
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "age1", timeoutTicks = 200)
    public static void oldestAdultDiesOfOldAge(GameTestHelper h) {
        Fresh.registry(h);
        var level = h.getLevel();
        Villager a = h.spawnWithNoFreeWill(EntityType.VILLAGER, 1, 2, 1);
        Villager b = h.spawnWithNoFreeWill(EntityType.VILLAGER, 3, 2, 1);
        Villager c = h.spawnWithNoFreeWill(EntityType.VILLAGER, 5, 2, 1);
        var reg = VillageRegistry.get(level);
        h.runAfterDelay(40, () -> {
            var village = reg.villageFor(level, a.blockPosition());
            long day = 100;
            reg.bornDay(a.getUUID(), day - 50);
            reg.bornDay(b.getUUID(), day - 10);
            reg.bornDay(c.getUUID(), day - 10);
            int old = io.github.gustathecreator.villagersoverhaul.Settings.lifespanDays;
            io.github.gustathecreator.villagersoverhaul.Settings.lifespanDays = 20;
            int died = io.github.gustathecreator.villagersoverhaul.village.Ageing.tick(level, reg, village, day);
            io.github.gustathecreator.villagersoverhaul.Settings.lifespanDays = old;
            h.assertTrue(died == 1 && a.isDeadOrDying() && !b.isDeadOrDying() && !c.isDeadOrDying(), "only the oldest should die");
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "perf1", timeoutTicks = 400)
    public static void dailyWorkStaysCheapWithManyVillagers(GameTestHelper h) {
        Fresh.registry(h);
        var level = h.getLevel();
        for (int i = 0; i < 40; i++) {
            h.spawnWithNoFreeWill(EntityType.VILLAGER, 1 + i % 8, 2, 1 + i / 8);
        }
        var reg = VillageRegistry.get(level);
        h.runAfterDelay(40, () -> {
            var village = reg.villageFor(level, h.absolutePos(new net.minecraft.core.BlockPos(2, 2, 2)));
            long t = System.nanoTime();
            for (int i = 0; i < 10; i++) {
                io.github.gustathecreator.villagersoverhaul.village.VillageStats.compute(level, village);
                io.github.gustathecreator.villagersoverhaul.village.Ageing.tick(level, reg, village, 1);
                io.github.gustathecreator.villagersoverhaul.village.Starvation.tick(level, reg, village);
                io.github.gustathecreator.villagersoverhaul.building.Construction.tick(level, reg, village);
            }
            long ms = (System.nanoTime() - t) / 1_000_000;
            io.github.gustathecreator.villagersoverhaul.Constants.LOG.info("PERF 10 daily rounds with 40 villagers: {} ms", ms);
            h.assertTrue(ms < 1000, "daily work too slow: " + ms + " ms");
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "names1", timeoutTicks = 500)
    public static void duplicateGeneratedNamesAreResolved(GameTestHelper h) {
        Fresh.registry(h);
        Villager a = h.spawnWithNoFreeWill(EntityType.VILLAGER, 3, 2, 4);
        Villager b = h.spawnWithNoFreeWill(EntityType.VILLAGER, 5, 2, 4);
        a.setCustomName(net.minecraft.network.chat.Component.literal("Wren"));
        b.setCustomName(net.minecraft.network.chat.Component.literal("Wren"));
        h.succeedWhen(() -> h.assertTrue(!a.getCustomName().getString().equals(b.getCustomName().getString()), "both are still " + a.getCustomName().getString()));
    }

    @GameTest(template = "empty", batch = "names2", timeoutTicks = 400)
    public static void playerGivenNamesAreNeverRenamed(GameTestHelper h) {
        Fresh.registry(h);
        Villager a = h.spawnWithNoFreeWill(EntityType.VILLAGER, 3, 2, 4);
        Villager b = h.spawnWithNoFreeWill(EntityType.VILLAGER, 5, 2, 4);
        a.setCustomName(net.minecraft.network.chat.Component.literal("Bob the Great"));
        b.setCustomName(net.minecraft.network.chat.Component.literal("Bob the Great"));
        h.runAfterDelay(300, () -> {
            h.assertTrue(a.getCustomName().getString().equals("Bob the Great") && b.getCustomName().getString().equals("Bob the Great"), "a player-given name was changed");
            h.succeed();
        });
    }
}
