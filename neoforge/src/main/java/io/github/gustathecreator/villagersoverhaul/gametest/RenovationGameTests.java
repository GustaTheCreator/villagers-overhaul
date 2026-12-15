package io.github.gustathecreator.villagersoverhaul.gametest;

import io.github.gustathecreator.villagersoverhaul.Constants;
import io.github.gustathecreator.villagersoverhaul.Settings;
import io.github.gustathecreator.villagersoverhaul.village.Renovate;
import io.github.gustathecreator.villagersoverhaul.village.VillageRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public class RenovationGameTests {

    /** A 5x5 house (floor y=1, walls y 2..4, roof y=5) with a bed at 3,2,3; {@code gapWall} leaves the north wall out. */
    private static void house(GameTestHelper h, boolean gapWall, boolean roof) {
        clear(h); // the shared test world may hold leftovers around the structure
        var planks = Blocks.OAK_PLANKS.defaultBlockState();
        for (int x = 1; x <= 5; x++) {
            for (int z = 1; z <= 5; z++) {
                h.setBlock(new BlockPos(x, 1, z), Blocks.COBBLESTONE.defaultBlockState());
                if (roof) {
                    h.setBlock(new BlockPos(x, 5, z), planks);
                }
                boolean edge = x == 1 || x == 5 || z == 1 || z == 5;
                if (edge && !(gapWall && z == 1 && x > 1 && x < 5)) {
                    for (int y = 2; y <= 4; y++) {
                        h.setBlock(new BlockPos(x, y, z), planks);
                    }
                }
            }
        }
        var bed = Blocks.RED_BED.defaultBlockState().setValue(BedBlock.FACING, Direction.SOUTH);
        h.setBlock(new BlockPos(3, 2, 3), bed.setValue(BedBlock.PART, BedPart.FOOT));
        h.setBlock(new BlockPos(3, 2, 4), bed.setValue(BedBlock.PART, BedPart.HEAD));
    }

    private static void clear(GameTestHelper h) {
        for (int x = 0; x <= 7; x++) {
            for (int z = 0; z <= 7; z++) {
                for (int y = 1; y <= 7; y++) {
                    h.setBlock(new BlockPos(x, y, z), Blocks.AIR.defaultBlockState());
                }
            }
        }
    }

    @GameTest(template = "empty", batch = "renovate2", timeoutTicks = 200)
    public static void missingRoofIsFilledAndSettingOffStops(GameTestHelper h) {
        Fresh.registry(h);
        var level = h.getLevel();
        house(h, false, false);
        Villager v = h.spawnWithNoFreeWill(EntityType.VILLAGER, 3, 2, 3);
        var reg = VillageRegistry.get(level);
        h.runAfterDelay(20, () -> {
            var village = reg.villageFor(level, v.blockPosition());
            reg.stockOf(village).add("minecraft:oak_planks", 500);
            Settings.renovate = false;
            h.assertTrue(Renovate.tick(level, reg, village) == 0, "renovated while disabled");
            Settings.renovate = true;
            int saved = Settings.repairPerDay;
            Settings.repairPerDay = 1000;
            Renovate.tick(level, reg, village);
            Settings.repairPerDay = saved;
            for (int x = 2; x <= 4; x++) {
                for (int z = 2; z <= 4; z++) {
                    h.assertTrue(level.getBlockState(h.absolutePos(new BlockPos(x, 5, z))).is(Blocks.OAK_PLANKS), "no roof at " + x + "," + z);
                }
            }
            clear(h);
            h.succeed();
        });
    }
}
