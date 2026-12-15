package io.github.gustathecreator.villagersoverhaul;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import io.github.gustathecreator.villagersoverhaul.calendar.Calendar;
import io.github.gustathecreator.villagersoverhaul.location.Location;
import io.github.gustathecreator.villagersoverhaul.village.Village;
import io.github.gustathecreator.villagersoverhaul.village.VillageNeeds;
import io.github.gustathecreator.villagersoverhaul.village.VillageRegistry;
import io.github.gustathecreator.villagersoverhaul.village.VillageStats;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;

/** `/villagers date | village | donate | location add|list`. */
public final class VillagerCommands {
    private static final SuggestionProvider<CommandSourceStack> TYPES = (c, b) -> SharedSuggestionProvider.suggest(Location.TYPES, b);

    private static final SuggestionProvider<CommandSourceStack> BLUEPRINTS = (c, b) -> SharedSuggestionProvider.suggest(io.github.gustathecreator.villagersoverhaul.building.Blueprints.names(), b);

    private VillagerCommands() {}

    public static void register(CommandDispatcher<CommandSourceStack> d) {
        d.register(Commands.literal("villagers")
                .then(Commands.literal("date").executes(VillagerCommands::date))
                .then(Commands.literal("village").executes(VillagerCommands::village))
                .then(Commands.literal("donate").executes(VillagerCommands::donate))
                .then(Commands.literal("build").requires(s -> s.hasPermission(2))
                        .then(Commands.literal("status").executes(VillagerCommands::buildStatus))
                        .then(Commands.literal("cancel").executes(VillagerCommands::buildCancel))
                        .then(Commands.argument("blueprint", StringArgumentType.word()).suggests(BLUEPRINTS).executes(VillagerCommands::build)))
                .then(Commands.literal("demolish").requires(s -> s.hasPermission(2)).executes(VillagerCommands::demolish))
                .then(Commands.literal("location")
                        .then(Commands.literal("list").executes(VillagerCommands::listLocations))
                        .then(Commands.literal("add").requires(s -> s.hasPermission(2))
                                .then(Commands.argument("type", StringArgumentType.word()).suggests(TYPES)
                                        .then(Commands.argument("from", BlockPosArgument.blockPos())
                                                .then(Commands.argument("to", BlockPosArgument.blockPos()).executes(VillagerCommands::addLocation)))))));
    }

    private static int say(CommandContext<CommandSourceStack> c, String text) {
        c.getSource().sendSuccess(() -> Component.literal(text), false);
        return 1;
    }

    private static int fail(CommandContext<CommandSourceStack> c, String text) {
        c.getSource().sendFailure(Component.literal(text));
        return 0;
    }

    private static Village here(CommandContext<CommandSourceStack> c) {
        return VillageRegistry.get(c.getSource().getLevel())
                .villageAt(BlockPos.containing(c.getSource().getPosition()), VillageRegistry.VILLAGE_RADIUS);
    }

    private static int date(CommandContext<CommandSourceStack> c) {
        return say(c, Calendar.at(c.getSource().getLevel().getDayTime(), Settings.daysPerWeek, Settings.daysPerMonth, Settings.monthsPerYear).toString());
    }

    private static int village(CommandContext<CommandSourceStack> c) {
        var level = c.getSource().getLevel();
        Village v = here(c);
        if (v == null) {
            return fail(c, "No village here");
        }
        var stats = VillageStats.compute(level, v);
        var stock = io.github.gustathecreator.villagersoverhaul.board.BoardStock.view(level, VillageRegistry.get(level), v);
        say(c, v.name());
        stats.lines().forEach(line -> say(c, line));
        say(c, "Stock: " + stock.view());
        var needs = VillageNeeds.of(stats, stock);
        say(c, "Needs: " + (needs.isEmpty() ? "none" : needs));
        return say(c, "Reputation: " + io.github.gustathecreator.villagersoverhaul.village.Pricing.reputation(VillageRegistry.get(level).donated(v), VillageRegistry.get(level).penalty(v)));
    }

    /** Stand-in for the Town Hall board: hands the held stack to the village stock. */
    private static int donate(CommandContext<CommandSourceStack> c) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        var player = c.getSource().getPlayerOrException();
        Village v = here(c);
        var held = player.getMainHandItem();
        if (v == null || held.isEmpty()) {
            return fail(c, v == null ? "No village here" : "Hold an item");
        }
        int n = held.getCount();
        VillageRegistry.get(c.getSource().getLevel()).stockOf(v).add(BuiltInRegistries.ITEM.getKey(held.getItem()).toString(), n);
        held.setCount(0);
        VillageRegistry.get(c.getSource().getLevel()).addDonation(v, n);
        return say(c, "Donated " + n + " to " + v.name());
    }

    private static int addLocation(CommandContext<CommandSourceStack> c) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        String type = StringArgumentType.getString(c, "type");
        if (!Location.TYPES.contains(type)) {
            return fail(c, "Unknown type; use one of " + Location.TYPES);
        }
        BlockPos a = BlockPosArgument.getLoadedBlockPos(c, "from");
        BlockPos b = BlockPosArgument.getLoadedBlockPos(c, "to");
        var reg = VillageRegistry.get(c.getSource().getLevel());
        reg.locations.add(Location.of(type, a.getX(), a.getY(), a.getZ(), b.getX(), b.getY(), b.getZ()));
        reg.setDirty();
        return say(c, "Added " + type);
    }

    private static int build(CommandContext<CommandSourceStack> c) {
        var level = c.getSource().getLevel();
        BlockPos at = BlockPos.containing(c.getSource().getPosition());
        var site = io.github.gustathecreator.villagersoverhaul.building.Construction.start(level, VillageRegistry.get(level), StringArgumentType.getString(c, "blueprint"), at.getX(), at.getZ());
        if (site == null) {
            return fail(c, "Unknown blueprint; use one of " + io.github.gustathecreator.villagersoverhaul.building.Blueprints.names());
        }
        return say(c, "Site started at " + site.origin.toShortString() + " (" + site.style + " style). Stock the village with materials; villagers build " + io.github.gustathecreator.villagersoverhaul.Settings.buildPerDay + " blocks a day.");
    }

    /** Drops every build site of the village here; builders on those sites stop on their next tick. */
    private static int buildCancel(CommandContext<CommandSourceStack> c) {
        Village v = here(c);
        if (v == null) {
            return fail(c, "No village here");
        }
        var sites = VillageRegistry.get(c.getSource().getLevel()).buildSitesOf(v);
        int n = sites.size();
        if (n == 0) {
            return fail(c, "No build sites");
        }
        sites.clear();
        VillageRegistry.get(c.getSource().getLevel()).setDirty();
        return say(c, "Cancelled " + n + " build site(s) of " + v.name());
    }

    /** Takes down the building (finished or under way) nearest to the sender and refunds what it paid. */
    private static int demolish(CommandContext<CommandSourceStack> c) {
        var level = c.getSource().getLevel();
        Village v = here(c);
        if (v == null) {
            return fail(c, "No village here");
        }
        var reg = VillageRegistry.get(level);
        var site = io.github.gustathecreator.villagersoverhaul.building.Demolition.nearest(reg, v, BlockPos.containing(c.getSource().getPosition()));
        if (site == null) {
            return fail(c, "No building to demolish");
        }
        int refunded = io.github.gustathecreator.villagersoverhaul.building.Demolition.demolish(level, reg, v, site);
        return say(c, "Demolished " + site.blueprint + " at " + site.origin.toShortString() + ", " + refunded + " items back to the stock");
    }

    private static int buildStatus(CommandContext<CommandSourceStack> c) {
        var level = c.getSource().getLevel();
        var reg = VillageRegistry.get(level);
        int n = 0;
        for (var v : reg.villages) {
            for (var s : reg.buildSitesOf(v)) {
                var bp = io.github.gustathecreator.villagersoverhaul.building.Blueprints.get(s.blueprint);
                say(c, v.name() + ": " + s.blueprint + " at " + s.origin.toShortString() + " " + s.progress + "/" + (bp == null ? "?" : bp.steps().size())
                        + (io.github.gustathecreator.villagersoverhaul.building.Construction.blocker(level, s) == null ? "" : " blocked by " + io.github.gustathecreator.villagersoverhaul.building.Construction.blocker(level, s)));
                n++;
            }
        }
        for (var v : reg.villages) {
            for (var s : reg.finishedOf(v)) {
                say(c, v.name() + ": " + s.blueprint + " at " + s.origin.toShortString() + " finished" + (io.github.gustathecreator.villagersoverhaul.building.Obsolete.is(s) ? " (obsolete: empty " + s.emptyDays + " days)" : ""));
                n++;
            }
        }
        return n == 0 ? say(c, "No build sites") : n;
    }

    private static int listLocations(CommandContext<CommandSourceStack> c) {
        var all = VillageRegistry.get(c.getSource().getLevel()).locations;
        if (all.isEmpty()) {
            return say(c, "No locations");
        }
        all.forEach(l -> say(c, l.type() + " " + l.minX() + "," + l.minY() + "," + l.minZ() + " to " + l.maxX() + "," + l.maxY() + "," + l.maxZ()));
        return all.size();
    }
}
