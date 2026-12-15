package io.github.gustathecreator.villagersoverhaul.building;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import java.util.HashMap;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;

/** All blueprints loaded from {@code data/<namespace>/blueprints/<name>.json}; reloaded with datapacks. */
public class Blueprints extends SimpleJsonResourceReloadListener {
    private static volatile Map<String, Blueprint> all = Map.of();

    public Blueprints() {
        super(new Gson(), "blueprints");
    }

    public static Blueprint get(String name) {
        return all.get(name);
    }

    /** The biome's variant of a blueprint ("hut" becomes "hut_arid" in a desert) when one exists, else the plain one. */
    public static String variantName(String name, String biomePath) {
        String v = name + BiomeStyle.variant(biomePath);
        return all.containsKey(v) ? v : name;
    }

    public static java.util.Set<String> names() {
        return all.keySet();
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager manager, ProfilerFiller profiler) {
        Map<String, Blueprint> loaded = new TreeMap<>();
        files.forEach((id, json) -> {
            try {
                loaded.put(id.getPath(), Blueprint.fromJson(id.getPath(), json.getAsJsonObject()));
            } catch (RuntimeException e) {
                io.github.gustathecreator.villagersoverhaul.Constants.LOG.error("Bad blueprint {}: {}", id, e.toString());
            }
        });
        all = new HashMap<>(loaded);
    }
}
