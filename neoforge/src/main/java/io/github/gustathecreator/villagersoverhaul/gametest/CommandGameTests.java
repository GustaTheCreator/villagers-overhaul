package io.github.gustathecreator.villagersoverhaul.gametest;

import io.github.gustathecreator.villagersoverhaul.Constants;
import io.github.gustathecreator.villagersoverhaul.village.VillageRegistry;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** /villagers build: op only, unknown blueprint refused, cancel clears the sites. */
@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public class CommandGameTests {
    private static CommandSourceStack source(GameTestHelper h, int permission) {
        var level = h.getLevel();
        var pos = h.absolutePos(new BlockPos(2, 2, 2));
        return level.getServer().createCommandSourceStack().withLevel(level).withPosition(pos.getCenter()).withPermission(permission);
    }

    private static int run(GameTestHelper h, int permission, String command) {
        var src = source(h, permission);
        var parse = h.getLevel().getServer().getCommands().getDispatcher().parse(command, src);
        if (!parse.getExceptions().isEmpty() || parse.getReader().canRead()) {
            return -1; // not even parsed: the node requirement refused it
        }
        try {
            return h.getLevel().getServer().getCommands().getDispatcher().execute(parse);
        } catch (com.mojang.brigadier.exceptions.CommandSyntaxException e) {
            return -1;
        }
    }

    @GameTest(template = "empty", batch = "cmd1", timeoutTicks = 40)
    public static void buildNeedsOp(GameTestHelper h) {
        Fresh.registry(h);
        h.assertTrue(run(h, 0, "villagers build hut") == -1, "non-op could run /villagers build");
        h.assertTrue(run(h, 0, "villagers build cancel") == -1, "non-op could run /villagers build cancel");
        h.assertTrue(run(h, 0, "villagers date") != -1, "everyone should run /villagers date");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "cmd2", timeoutTicks = 40)
    public static void unknownBlueprintIsRefused(GameTestHelper h) {
        Fresh.registry(h);
        var reg = VillageRegistry.get(h.getLevel());
        int r = run(h, 2, "villagers build no_such_blueprint");
        h.assertTrue(r == 0, "unknown blueprint returned " + r);
        h.assertTrue(reg.villages.stream().allMatch(v -> reg.buildSitesOf(v).isEmpty()), "a site was created");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "cmd3", timeoutTicks = 40)
    public static void cancelDropsTheSites(GameTestHelper h) {
        Fresh.registry(h);
        var level = h.getLevel();
        var reg = VillageRegistry.get(level);
        var at = h.absolutePos(new BlockPos(2, 2, 2));
        var village = reg.villageFor(level, at);
        io.github.gustathecreator.villagersoverhaul.building.Construction.start(level, reg, "hut", at.getX(), at.getZ());
        h.assertTrue(reg.buildSitesOf(village).size() == 1, "site not started");
        h.assertTrue(run(h, 2, "villagers build cancel") == 1, "cancel failed");
        h.assertTrue(reg.buildSitesOf(village).isEmpty(), "site survived cancel");
        Fresh.registry(h);
        h.succeed();
    }
}
