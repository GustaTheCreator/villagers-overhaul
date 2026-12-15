package io.github.gustathecreator.villagersoverhaul.gametest;

import io.github.gustathecreator.villagersoverhaul.Constants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The six-part board: breaking any part, with no tool, drops exactly one board and removes every part. */
@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public class BoardLootGameTests {
    private static final ResourceLocation BOARD = ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "town_hall_board");

    private static void breakPart(GameTestHelper h, int px, int py) {
        Fresh.registry(h);
        var level = h.getLevel();
        var block = BuiltInRegistries.BLOCK.get(BOARD);
        BlockPos centre = h.absolutePos(new BlockPos(4, 2, 4));
        var state = block.defaultBlockState();
        level.setBlock(centre, state, 3);
        block.setPlacedBy(level, centre, state, null, new ItemStack(block));
        var parts = io.github.gustathecreator.villagersoverhaul.board.TownHallBoardBlock.parts(state, centre);
        h.assertTrue(parts.size() == 6, "board has " + parts.size() + " parts");
        for (var p : parts) {
            h.assertTrue(level.getBlockState(p).is(block), "part missing at " + p.toShortString());
        }
        // the part (px, py) sits at centre + clockwise offset (1 - px) and py up (facing north by default)
        BlockPos target = centre.relative(Direction.NORTH.getClockWise(), 1 - px).above(py);
        level.destroyBlock(target, true);
        h.runAfterDelay(5, () -> {
            int items = 0;
            for (ItemEntity e : level.getEntitiesOfClass(ItemEntity.class, new net.minecraft.world.phys.AABB(centre).inflate(6))) {
                if (e.getItem().is(block.asItem())) {
                    items += e.getItem().getCount();
                    e.discard();
                }
            }
            boolean allGone = parts.stream().noneMatch(p -> level.getBlockState(p).is(block));
            parts.forEach(p -> level.setBlock(p, Blocks.AIR.defaultBlockState(), 3));
            Fresh.registry(h);
            int n = items;
            h.assertTrue(n == 1, "dropped " + n + " boards");
            h.assertTrue(allGone, "some part survived");
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "bloot1", timeoutTicks = 60)
    public static void breakingTheCentreDropsOneBoard(GameTestHelper h) { breakPart(h, 1, 0); }

    @GameTest(template = "empty", batch = "bloot2", timeoutTicks = 60)
    public static void breakingATopCornerDropsOneBoard(GameTestHelper h) { breakPart(h, 2, 1); }
}
