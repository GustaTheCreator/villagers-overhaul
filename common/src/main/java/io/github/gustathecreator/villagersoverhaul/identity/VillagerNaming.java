package io.github.gustathecreator.villagersoverhaul.identity;

import com.google.gson.Gson;
import io.github.gustathecreator.villagersoverhaul.Constants;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.npc.Villager;

/** Gives each villager a persistent display name (vanilla CustomName is saved in NBT already). */
public final class VillagerNaming {
    private static final double NEIGHBOUR_RADIUS = 96;
    // ponytail: names read from the classpath, not a datapack reload listener; move to datapack when content packs matter.
    private static final java.util.Map<String, List<String>> pools = new java.util.HashMap<>();

    private VillagerNaming() {}

    public static void ensureNamed(Villager villager) {
        if (villager.level().isClientSide() || villager.hasCustomName()) {
            return;
        }
        Set<String> taken = new HashSet<>();
        for (Villager other : villager.level().getEntitiesOfClass(Villager.class, villager.getBoundingBox().inflate(NEIGHBOUR_RADIUS))) {
            if (other.hasCustomName()) {
                taken.add(other.getCustomName().getString());
            }
        }
        long seed = villager.getUUID().getLeastSignificantBits();
        villager.setCustomName(Component.literal(NameGenerator.generate(seed, pool(villager), taken)));
    }

    /**
     * Villagers that load in the same tick cannot see each other's names in {@link #ensureNamed}, so two can end up
     * with the same one. Later, when all are loaded, the one with the higher UUID takes a new name. Names given by
     * players (not from our pool) are never touched.
     */
    public static void fixDuplicate(Villager villager) {
        if (villager.level().isClientSide() || !villager.hasCustomName()) {
            return;
        }
        String mine = villager.getCustomName().getString();
        if (!pool(villager).contains(mine.replaceFirst(" [IVXLCDM]+$", ""))) {
            return;
        }
        Set<String> taken = new HashSet<>();
        boolean clash = false;
        for (Villager other : villager.level().getEntitiesOfClass(Villager.class, villager.getBoundingBox().inflate(NEIGHBOUR_RADIUS))) {
            if (other != villager && other.hasCustomName()) {
                String name = other.getCustomName().getString();
                taken.add(name);
                clash |= name.equals(mine) && other.getUUID().compareTo(villager.getUUID()) < 0;
            }
        }
        if (clash) {
            villager.setCustomName(Component.literal(NameGenerator.generate(villager.getUUID().getLeastSignificantBits(), pool(villager), taken)));
        }
    }

    /** The name pool for the biome the villager stands in: names.json, names_arid.json or names_tropical.json. */
    private static List<String> pool(Villager villager) {
        String biome = villager.level().getBiome(villager.blockPosition()).unwrapKey().map(k -> k.location().getPath()).orElse("");
        String culture = NameGenerator.culture(biome);
        return pools.computeIfAbsent(culture, c -> {
            String file = c.isEmpty() ? "names.json" : "names_" + c + ".json";
            try (var in = VillagerNaming.class.getResourceAsStream("/data/" + Constants.MOD_ID + "/" + file)) {
                return List.of(new Gson().fromJson(new InputStreamReader(in, StandardCharsets.UTF_8), String[].class));
            } catch (IOException e) {
                throw new IllegalStateException("cannot read " + file, e);
            }
        });
    }
}
