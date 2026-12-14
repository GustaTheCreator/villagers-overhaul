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
        bed(h, new BlockPos(2, 2, 2));
        Villager v = villager(h, 4, 4);
        h.succeedWhen(() -> h.assertTrue(v.getBrain().getMemory(MemoryModuleType.HOME).isPresent(), "no HOME"));
    }

    @GameTest(template = "empty", batch = "bed2", timeoutTicks = 400)
    public static void twoVillagersOneBedOnlyOneHome(GameTestHelper h) {
        bed(h, new BlockPos(2, 2, 2));
        Villager a = villager(h, 4, 4);
        Villager b = villager(h, 5, 4);
        h.runAfterDelay(300, () -> {
            boolean ha = a.getBrain().getMemory(MemoryModuleType.HOME).isPresent();
            boolean hb = b.getBrain().getMemory(MemoryModuleType.HOME).isPresent();
            if (ha == hb) {
                h.fail("expected exactly one villager with HOME, got " + ha + "/" + hb);
            } else {
                h.succeed();
            }
        });
    }

    @GameTest(template = "empty", batch = "bed3", timeoutTicks = 500)
    public static void twoBedsTwoDifferentHomes(GameTestHelper h) {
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

    private static void worker(GameTestHelper h, net.minecraft.world.entity.npc.VillagerProfession prof, net.minecraft.world.item.Item tool) {
        BlockPos site = new BlockPos(3, 2, 3);
        Villager v = villager(h, 3, 3);
        v.setVillagerData(v.getVillagerData().setProfession(prof));
        v.getBrain().setMemory(MemoryModuleType.JOB_SITE, net.minecraft.core.GlobalPos.of(h.getLevel().dimension(), h.absolutePos(site)));
        v.getBrain().setActiveActivityIfPossible(net.minecraft.world.entity.schedule.Activity.WORK);
        h.succeedWhen(() -> h.assertTrue(v.getMainHandItem().is(tool), "tool not held"));
    }

    @GameTest(template = "empty", batch = "work1", timeoutTicks = 200)
    public static void farmerHoldsHoe(GameTestHelper h) {
        worker(h, net.minecraft.world.entity.npc.VillagerProfession.FARMER, net.minecraft.world.item.Items.IRON_HOE);
    }

    @GameTest(template = "empty", batch = "work2", timeoutTicks = 200)
    public static void librarianHoldsBook(GameTestHelper h) {
        worker(h, net.minecraft.world.entity.npc.VillagerProfession.LIBRARIAN, net.minecraft.world.item.Items.BOOK);
    }

    @GameTest(template = "empty", batch = "work3", timeoutTicks = 200)
    public static void smithHoldsPickaxe(GameTestHelper h) {
        worker(h, net.minecraft.world.entity.npc.VillagerProfession.TOOLSMITH, net.minecraft.world.item.Items.IRON_PICKAXE);
    }
}
