package io.github.gustathecreator.villagersoverhaul.village;

import io.github.gustathecreator.villagersoverhaul.Constants;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * Per-level record of who owns which bed and job site. Beds themselves are not stored: vanilla
 * villages are "adopted" by scanning POIs on demand ({@link #freeBeds}).
 */
public final class VillageRegistry extends SavedData {
    private static final String NAME = Constants.MOD_ID + "_registry";

    public final ClaimTable beds = new ClaimTable();
    public final ClaimTable sites = new ClaimTable();

    public static VillageRegistry get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(new SavedData.Factory<VillageRegistry>(VillageRegistry::new, VillageRegistry::load, null), NAME);
    }

    /** Unclaimed bed POIs within radius of center, closest first. */
    public List<BlockPos> freeBeds(ServerLevel level, BlockPos center, int radius) {
        return level.getPoiManager()
                .getInRange(h -> h.is(PoiTypes.HOME), center, radius, PoiManager.Occupancy.ANY)
                .map(r -> r.getPos())
                .filter(p -> beds.isFree(p.asLong()))
                .sorted(java.util.Comparator.comparingDouble(p -> p.distSqr(center)))
                .toList();
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.put("beds", write(beds));
        tag.put("sites", write(sites));
        return tag;
    }

    private static VillageRegistry load(CompoundTag tag, HolderLookup.Provider registries) {
        VillageRegistry r = new VillageRegistry();
        read(tag.getList("beds", Tag.TAG_COMPOUND), r.beds);
        read(tag.getList("sites", Tag.TAG_COMPOUND), r.sites);
        return r;
    }

    private static ListTag write(ClaimTable table) {
        ListTag list = new ListTag();
        for (var e : table.entries()) {
            CompoundTag c = new CompoundTag();
            c.putLong("pos", e.getKey());
            c.putUUID("owner", e.getValue());
            list.add(c);
        }
        return list;
    }

    private static void read(ListTag list, ClaimTable table) {
        for (Tag t : list) {
            CompoundTag c = (CompoundTag) t;
            table.claim(c.getLong("pos"), c.getUUID("owner"));
        }
    }
}
