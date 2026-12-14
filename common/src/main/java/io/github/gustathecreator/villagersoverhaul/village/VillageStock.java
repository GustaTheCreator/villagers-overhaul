package io.github.gustathecreator.villagersoverhaul.village;

import java.util.Map;
import java.util.TreeMap;
import net.minecraft.nbt.CompoundTag;

/** Shared item stock of one village: item id (e.g. "minecraft:bread") to count. Pure apart from NBT. */
public final class VillageStock {
    private final Map<String, Integer> items = new TreeMap<>();

    public void add(String item, int count) {
        if (count > 0) {
            items.merge(item, count, Integer::sum);
        }
    }

    /** Removes count of item; false (and no change) if there is not enough. */
    public boolean take(String item, int count) {
        int have = count(item);
        if (count <= 0 || have < count) {
            return false;
        }
        if (have == count) {
            items.remove(item);
        } else {
            items.put(item, have - count);
        }
        return true;
    }

    public int count(String item) {
        return items.getOrDefault(item, 0);
    }

    public Map<String, Integer> view() {
        return java.util.Collections.unmodifiableMap(items);
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        items.forEach(tag::putInt);
        return tag;
    }

    public static VillageStock load(CompoundTag tag) {
        VillageStock s = new VillageStock();
        for (String key : tag.getAllKeys()) {
            s.add(key, tag.getInt(key));
        }
        return s;
    }
}
