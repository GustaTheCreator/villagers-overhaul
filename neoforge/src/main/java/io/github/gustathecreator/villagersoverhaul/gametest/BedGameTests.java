package io.github.gustathecreator.villagersoverhaul.gametest;

import io.github.gustathecreator.villagersoverhaul.Constants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.BedBlock;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public class BedGameTests {

    private static void bed(GameTestHelper h, BlockPos foot) {
        var state = Blocks.RED_BED.defaultBlockState().setValue(BedBlock.FACING, Direction.EAST);
        h.setBlock(foot, state.setValue(BedBlock.PART, BedPart.FOOT));
        h.setBlock(foot.east(), state.setValue(BedBlock.PART, BedPart.HEAD));
    }

    private static Villager villager(GameTestHelper h, int x, int z) {
        Villager v = h.spawnWithNoFreeWill(EntityType.VILLAGER, x, 2, z);
        return v;
    }

    @GameTest(template = "empty", batch = "bed1", timeoutTicks = 400)
    public static void villagerGetsBedAndKeepsIt(GameTestHelper h) {
        Fresh.registry(h);
        bed(h, new BlockPos(2, 2, 2));
        Villager v = villager(h, 4, 4);
        h.succeedWhen(() -> h.assertTrue(v.getBrain().getMemory(MemoryModuleType.HOME).isPresent(), "no HOME"));
    }

    @GameTest(template = "empty", batch = "bed2", timeoutTicks = 700)
    public static void twoVillagersOneBedOnlyOneHome(GameTestHelper h) {
        Fresh.registry(h);
        bed(h, new BlockPos(2, 2, 2));
        Villager a = villager(h, 4, 4);
        Villager b = villager(h, 5, 4);
        h.runAfterDelay(600, () -> {
            // count only beds inside this test's area: leftovers of other tests may sit within the search radius
            var bounds = h.getBounds();
            long inside = java.util.stream.Stream.of(a, b)
                    .map(v -> v.getBrain().getMemory(MemoryModuleType.HOME))
                    .flatMap(java.util.Optional::stream)
                    .filter(g -> bounds.contains(net.minecraft.world.phys.Vec3.atCenterOf(g.pos())))
                    .count();
            if (inside != 1) {
                h.fail("expected exactly one villager with the test bed as HOME, got " + inside);
            } else {
                h.succeed();
            }
        });
    }

    @GameTest(template = "empty", batch = "bed3", timeoutTicks = 500)
    public static void twoBedsTwoDifferentHomes(GameTestHelper h) {
        Fresh.registry(h);
        bed(h, new BlockPos(2, 2, 2));
        bed(h, new BlockPos(2, 2, 6));
        Villager a = villager(h, 4, 4);
        Villager b = villager(h, 5, 4);
        h.runAfterDelay(300, () -> {
            var ha = a.getBrain().getMemory(MemoryModuleType.HOME);
            var hb = b.getBrain().getMemory(MemoryModuleType.HOME);
            if (ha.isEmpty() || hb.isEmpty() || ha.equals(hb)) {
                h.fail("expected two different HOMEs: " + ha + " / " + hb);
            } else {
                h.succeed();
            }
        });
    }

    @GameTest(template = "empty", batch = "edge1", timeoutTicks = 500)
    public static void brokenBedIsReplacedByFreeBed(GameTestHelper h) {
        Fresh.registry(h);
        BlockPos first = new BlockPos(2, 2, 2);
        bed(h, first);
        Villager v = villager(h, 4, 4);
        h.runAfterDelay(100, () -> {
            var home = v.getBrain().getMemory(MemoryModuleType.HOME);
            if (home.isEmpty() || !home.get().pos().equals(h.absolutePos(first)) && !home.get().pos().equals(h.absolutePos(first.east()))) {
                h.fail("no HOME on first bed: " + home);
                return;
            }
            BlockPos second = new BlockPos(2, 2, 6);
            bed(h, second);
            h.setBlock(first, Blocks.AIR);
            h.setBlock(first.east(), Blocks.AIR);
            h.runAfterDelay(200, () -> {
                var later = v.getBrain().getMemory(MemoryModuleType.HOME);
                h.assertTrue(later.isPresent() && (later.get().pos().equals(h.absolutePos(second)) || later.get().pos().equals(h.absolutePos(second.east()))),
                        "expected HOME on the second bed, got " + later);
                h.succeed();
            });
        });
    }

    @GameTest(template = "empty", batch = "edge2", timeoutTicks = 500)
    public static void deadVillagerFreesBed(GameTestHelper h) {
        Fresh.registry(h);
        bed(h, new BlockPos(2, 2, 2));
        Villager a = villager(h, 4, 4);
        h.runAfterDelay(100, () -> {
            if (a.getBrain().getMemory(MemoryModuleType.HOME).isEmpty()) {
                h.fail("first villager got no HOME");
                return;
            }
            Villager b = villager(h, 5, 4);
            a.kill();
            h.runAfterDelay(200, () -> {
                h.assertTrue(b.getBrain().getMemory(MemoryModuleType.HOME).isPresent(), "second villager did not inherit the freed bed");
                h.succeed();
            });
        });
    }

    private static Villager jobber(GameTestHelper h, int x, net.minecraft.world.entity.npc.VillagerProfession prof, BlockPos site) {
        Villager v = villager(h, x, 4);
        v.setVillagerData(v.getVillagerData().setProfession(prof));
        v.getBrain().setMemory(MemoryModuleType.JOB_SITE, net.minecraft.core.GlobalPos.of(h.getLevel().dimension(), h.absolutePos(site)));
        return v;
    }

    private static io.github.gustathecreator.villagersoverhaul.village.VillageRegistry reg(GameTestHelper h) {
        return io.github.gustathecreator.villagersoverhaul.village.VillageRegistry.get(h.getLevel());
    }

    @GameTest(template = "empty", batch = "site1", timeoutTicks = 400)
    public static void twoFarmersOneComposterOnlyOneJobSite(GameTestHelper h) {
        Fresh.registry(h);
        BlockPos site = new BlockPos(2, 2, 2);
        h.setBlock(site, Blocks.COMPOSTER);
        var farmer = net.minecraft.world.entity.npc.VillagerProfession.FARMER;
        Villager a = jobber(h, 4, farmer, site);
        Villager b = jobber(h, 5, farmer, site);
        h.runAfterDelay(200, () -> {
            long n = java.util.stream.Stream.of(a, b).filter(v -> v.getBrain().getMemory(MemoryModuleType.JOB_SITE).isPresent()).count();
            h.assertTrue(n == 1, "expected exactly one villager to keep the job site, got " + n);
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "site2", timeoutTicks = 400)
    public static void removedWorkBlockReleasesJobSite(GameTestHelper h) {
        Fresh.registry(h);
        BlockPos site = new BlockPos(2, 2, 2);
        h.setBlock(site, Blocks.COMPOSTER);
        Villager v = jobber(h, 4, net.minecraft.world.entity.npc.VillagerProfession.FARMER, site);
        h.runAfterDelay(100, () -> {
            h.assertTrue(reg(h).sites.ownerOf(h.absolutePos(site).asLong()) != null, "site not claimed");
            h.setBlock(site, Blocks.AIR);
            h.runAfterDelay(100, () -> {
                h.assertTrue(v.getBrain().getMemory(MemoryModuleType.JOB_SITE).isEmpty(), "JOB_SITE kept after block removal");
                h.assertTrue(reg(h).sites.ownerOf(h.absolutePos(site).asLong()) == null, "claim not released");
                h.succeed();
            });
        });
    }

    @GameTest(template = "empty", batch = "site3", timeoutTicks = 500)
    public static void professionChangeReleasesOldSiteKeepsBedAndName(GameTestHelper h) {
        Fresh.registry(h);
        bed(h, new BlockPos(2, 2, 6));
        BlockPos site = new BlockPos(2, 2, 2);
        h.setBlock(site, Blocks.COMPOSTER);
        Villager v = jobber(h, 4, net.minecraft.world.entity.npc.VillagerProfession.FARMER, site);
        h.runAfterDelay(100, () -> {
            var name = v.getCustomName();
            var home = v.getBrain().getMemory(MemoryModuleType.HOME);
            h.assertTrue(name != null && home.isPresent(), "setup: name=" + name + " home=" + home);
            h.assertTrue(reg(h).sites.ownerOf(h.absolutePos(site).asLong()) != null, "site not claimed");
            v.setVillagerData(v.getVillagerData().setProfession(net.minecraft.world.entity.npc.VillagerProfession.LIBRARIAN));
            h.runAfterDelay(100, () -> {
                h.assertTrue(v.getBrain().getMemory(MemoryModuleType.JOB_SITE).isEmpty(), "old JOB_SITE kept");
                h.assertTrue(reg(h).sites.ownerOf(h.absolutePos(site).asLong()) == null, "old site claim not released");
                h.assertTrue(name.equals(v.getCustomName()) && home.equals(v.getBrain().getMemory(MemoryModuleType.HOME)), "name or bed lost");
                h.succeed();
            });
        });
    }

    @GameTest(template = "empty", batch = "edge3", timeoutTicks = 900)
    public static void occupiedBedDoesNotCostTheVillagerItsHome(GameTestHelper h) {
        Fresh.registry(h);
        BlockPos foot = new BlockPos(2, 2, 2);
        bed(h, foot);
        Villager v = h.spawn(EntityType.VILLAGER, 4, 2, 4); // vanilla AI on: it reacts to an occupied bed
        h.runAfterDelay(100, () -> {
            h.assertTrue(v.getBrain().getMemory(MemoryModuleType.HOME).isPresent(), "no HOME at start");
            setOccupied(h, foot, true);
            h.runAfterDelay(300, () -> {
                setOccupied(h, foot, false);
                h.runAfterDelay(300, () -> {
                    h.assertTrue(v.getBrain().getMemory(MemoryModuleType.HOME).isPresent(), "HOME lost after the bed was occupied");
                    h.assertTrue(reg(h).beds.ownedBy(v.getUUID()).size() == 1, "claim lost");
                    h.succeed();
                });
            });
        });
    }

    private static void setOccupied(GameTestHelper h, BlockPos foot, boolean on) {
        for (BlockPos p : new BlockPos[] {foot, foot.east()}) {
            h.setBlock(p, h.getBlockState(p).setValue(BedBlock.OCCUPIED, on));
        }
    }

    private static void worker(GameTestHelper h, net.minecraft.world.entity.npc.VillagerProfession prof, net.minecraft.world.item.Item tool) {
        for (int x = 2; x <= 4; x++) {
            for (int z = 1; z <= 3; z++) {
                h.setBlock(new BlockPos(x, 1, z), Blocks.STONE); // floor: the empty template has none
            }
        }
        BlockPos site = new BlockPos(3, 2, 1); // a real workstation: SiteAssigner drops a JOB_SITE that is not one
        h.setBlock(site, prof == net.minecraft.world.entity.npc.VillagerProfession.FARMER ? Blocks.COMPOSTER
                : prof == net.minecraft.world.entity.npc.VillagerProfession.LIBRARIAN ? Blocks.LECTERN : Blocks.SMITHING_TABLE);
        Villager v = villager(h, 3, 3);
        v.setVillagerData(v.getVillagerData().setProfession(prof));
        v.getBrain().setMemory(MemoryModuleType.JOB_SITE, net.minecraft.core.GlobalPos.of(h.getLevel().dimension(), h.absolutePos(site)));
        v.getBrain().setActiveActivityIfPossible(net.minecraft.world.entity.schedule.Activity.WORK);
        h.succeedWhen(() -> h.assertTrue(v.getMainHandItem().is(tool), "tool not held"));
    }

    @GameTest(template = "empty", batch = "work1", timeoutTicks = 200)
    public static void farmerHoldsHoe(GameTestHelper h) {
        Fresh.registry(h);
        worker(h, net.minecraft.world.entity.npc.VillagerProfession.FARMER, net.minecraft.world.item.Items.IRON_HOE);
    }

    @GameTest(template = "empty", batch = "work2", timeoutTicks = 200)
    public static void librarianHoldsBook(GameTestHelper h) {
        Fresh.registry(h);
        worker(h, net.minecraft.world.entity.npc.VillagerProfession.LIBRARIAN, net.minecraft.world.item.Items.BOOK);
    }

    @GameTest(template = "empty", batch = "work3", timeoutTicks = 200)
    public static void smithHoldsPickaxe(GameTestHelper h) {
        Fresh.registry(h);
        worker(h, net.minecraft.world.entity.npc.VillagerProfession.TOOLSMITH, net.minecraft.world.item.Items.IRON_PICKAXE);
    }

    @GameTest(template = "empty", batch = "ai1", timeoutTicks = 700)
    public static void vanillaAiKeepsAssignedBed(GameTestHelper h) {
        Fresh.registry(h);
        bed(h, new BlockPos(2, 2, 2));
        Villager v = h.spawn(EntityType.VILLAGER, 4, 2, 4); // vanilla AI on
        h.runAfterDelay(100, () -> {
            var first = v.getBrain().getMemory(MemoryModuleType.HOME);
            if (first.isEmpty()) {
                h.fail("no HOME after 100 ticks");
                return;
            }
            bed(h, new BlockPos(5, 2, 5)); // free bed, nearer to the villager
            h.runAfterDelay(500, () -> {
                var later = v.getBrain().getMemory(MemoryModuleType.HOME);
                if (later.equals(first)) {
                    h.succeed();
                } else {
                    h.fail("HOME changed: " + first + " -> " + later);
                }
            });
        });
    }

    @GameTest(template = "empty", batch = "farm1", timeoutTicks = 200)
    public static void farmerDepositsSurplusInBarrel(GameTestHelper h) {
        Fresh.registry(h);
        for (int x = 2; x <= 5; x++) {
            h.setBlock(new BlockPos(x, 1, 3), net.minecraft.world.level.block.Blocks.STONE); // floor: the empty template has none
        }
        BlockPos barrel = new BlockPos(4, 2, 3);
        h.setBlock(barrel, net.minecraft.world.level.block.Blocks.BARREL);
        h.setBlock(new BlockPos(3, 2, 1), Blocks.COMPOSTER);
        Villager v = villager(h, 3, 3);
        v.setVillagerData(v.getVillagerData().setProfession(net.minecraft.world.entity.npc.VillagerProfession.FARMER));
        v.getInventory().addItem(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.WHEAT, 12));
        v.getBrain().setMemory(MemoryModuleType.JOB_SITE, net.minecraft.core.GlobalPos.of(h.getLevel().dimension(), h.absolutePos(new BlockPos(3, 2, 1))));
        v.getBrain().setActiveActivityIfPossible(net.minecraft.world.entity.schedule.Activity.WORK);
        h.succeedWhen(() -> {
            var be = (net.minecraft.world.Container) h.getLevel().getBlockEntity(h.absolutePos(barrel));
            h.assertTrue(be.countItem(net.minecraft.world.item.Items.WHEAT) == 8 && v.getInventory().countItem(net.minecraft.world.item.Items.WHEAT) == 4,
                    "expected 8 wheat in barrel and 4 kept, got barrel=" + be.countItem(net.minecraft.world.item.Items.WHEAT));
        });
    }

    @GameTest(template = "empty", batch = "persist1", timeoutTicks = 400)
    public static void homeAndNameSurviveSaveAndLoad(GameTestHelper h) {
        Fresh.registry(h);
        bed(h, new BlockPos(2, 2, 2));
        Villager v = villager(h, 4, 4);
        h.runAfterDelay(100, () -> {
            var home = v.getBrain().getMemory(MemoryModuleType.HOME);
            if (home.isEmpty() || v.getCustomName() == null) {
                h.fail("setup: home=" + home + " name=" + v.getCustomName());
                return;
            }
            var tag = v.saveWithoutId(new net.minecraft.nbt.CompoundTag());
            Villager copy = EntityType.VILLAGER.create(h.getLevel());
            copy.load(tag);
            var registryTag = io.github.gustathecreator.villagersoverhaul.village.VillageRegistry.get(h.getLevel())
                    .save(new net.minecraft.nbt.CompoundTag(), h.getLevel().registryAccess());
            var reloaded = io.github.gustathecreator.villagersoverhaul.village.VillageRegistry.load(registryTag, h.getLevel().registryAccess());
            if (!copy.getCustomName().equals(v.getCustomName())) {
                h.fail("name lost: " + copy.getCustomName());
            } else if (!copy.getBrain().getMemory(MemoryModuleType.HOME).equals(home)) {
                h.fail("HOME lost: " + copy.getBrain().getMemory(MemoryModuleType.HOME));
            } else if (!v.getUUID().equals(reloaded.beds.ownerOf(home.get().pos().asLong()))) {
                h.fail("registry claim lost after reload");
            } else {
                h.succeed();
            }
        });
    }

    /** Real schedule, vanilla AI on: farmer finds the composter, works, and hauls surplus to the barrel. */
    @GameTest(template = "empty", batch = "sched1", timeoutTicks = 3000)
    public static void farmerFollowsRealScheduleAndHauls(GameTestHelper h) {
        Fresh.registry(h);
        for (int x = 0; x <= 8; x++) {
            for (int z = 0; z <= 8; z++) {
                h.setBlock(new BlockPos(x, 1, z), net.minecraft.world.level.block.Blocks.STONE);
            }
        }
        h.setBlock(new BlockPos(2, 2, 2), net.minecraft.world.level.block.Blocks.COMPOSTER);
        BlockPos barrel = new BlockPos(6, 2, 6);
        // a chest, not a barrel: barrels are the fisherman's job site and would hijack the villager
        h.setBlock(barrel, net.minecraft.world.level.block.Blocks.CHEST);
        h.getLevel().setDayTime(3000); // inside the WORK window (2000-9000)
        Villager v = h.spawn(EntityType.VILLAGER, 4, 2, 4);
        v.getInventory().addItem(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.WHEAT, 64));
        h.succeedWhen(() -> {
            var be = (net.minecraft.world.Container) h.getLevel().getBlockEntity(h.absolutePos(barrel));
            h.assertTrue(v.getVillagerData().getProfession() == net.minecraft.world.entity.npc.VillagerProfession.FARMER, "not a farmer yet: prof=" + v.getVillagerData().getProfession() + " job=" + v.getBrain().getMemory(MemoryModuleType.JOB_SITE) + " pot=" + v.getBrain().getMemory(MemoryModuleType.POTENTIAL_JOB_SITE) + " pos=" + v.blockPosition() + " baby=" + v.isBaby() + " time=" + h.getLevel().getDayTime() + " act=" + v.getBrain().getActiveActivities());
            h.assertTrue(be.countItem(net.minecraft.world.item.Items.WHEAT) > 0, "nothing hauled yet: pos=" + v.blockPosition() + " chest=" + h.absolutePos(barrel) + " wheat=" + v.getInventory().countItem(net.minecraft.world.item.Items.WHEAT) + " walk=" + v.getBrain().getMemory(MemoryModuleType.WALK_TARGET) + " time=" + h.getLevel().getDayTime() + " act=" + v.getBrain().getActiveActivities() + " job=" + v.getBrain().getMemory(MemoryModuleType.JOB_SITE).map(g -> g.pos().toString()).orElse("-"));
        });
    }
}
