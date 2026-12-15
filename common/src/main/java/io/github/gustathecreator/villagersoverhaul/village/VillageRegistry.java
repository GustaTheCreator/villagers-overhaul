package io.github.gustathecreator.villagersoverhaul.village;

import io.github.gustathecreator.villagersoverhaul.Constants;
import io.github.gustathecreator.villagersoverhaul.identity.NameGenerator;
import java.util.ArrayList;
import java.util.HashSet;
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
    public final List<Village> villages = new ArrayList<>();
    public final List<io.github.gustathecreator.villagersoverhaul.location.Location> locations = new ArrayList<>();
    private final java.util.Map<Long, Long> donated = new java.util.HashMap<>();
    private final java.util.Map<Long, Long> penalty = new java.util.HashMap<>();
    private final java.util.Map<Long, java.util.Map<String, Integer>> built = new java.util.HashMap<>();
    private final java.util.Map<java.util.UUID, Long> born = new java.util.HashMap<>();
    private final java.util.Map<Long, Integer> hungry = new java.util.HashMap<>();
    private final java.util.Map<Long, Long> lastSeen = new java.util.HashMap<>();
    private final java.util.Map<Long, Long> boards = new java.util.HashMap<>();
    private final java.util.Map<Long, Long> lastGrowth = new java.util.HashMap<>();
    private final java.util.Map<Long, Long> lastGrowthCheck = new java.util.HashMap<>(); // not saved: only limits checks to one per day
    private final java.util.Map<Long, DamageLog> damage = new java.util.HashMap<>();
    private final java.util.Map<Long, List<io.github.gustathecreator.villagersoverhaul.building.BuildSite>> buildSites = new java.util.HashMap<>();
    private final java.util.Map<Long, List<io.github.gustathecreator.villagersoverhaul.building.BuildSite>> finished = new java.util.HashMap<>();
    private final java.util.Map<Long, VillageStock> stocks = new java.util.HashMap<>();

    /** Horizontal distance from a village centre within which a position belongs to that village. */
    public static final int VILLAGE_RADIUS = 80;
    private static final int BELL_SEARCH = 48;

    public static VillageRegistry get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(new SavedData.Factory<VillageRegistry>(VillageRegistry::new, VillageRegistry::load, null), NAME);
    }

    /** Forgets everything. For GameTests only: every test starts in an empty registry, so neighbouring tests cannot influence each other. */
    public void reset() {
        beds.clear();
        sites.clear();
        villages.clear();
        locations.clear();
        donated.clear();
        penalty.clear();
        built.clear();
        born.clear();
        hungry.clear();
        lastSeen.clear();
        boards.clear();
        lastGrowth.clear();
        lastGrowthCheck.clear();
        damage.clear();
        buildSites.clear();
        finished.clear();
        stocks.clear();
        setDirty();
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

    public void registerBoard(Village village, BlockPos pos) {
        if (!java.util.Objects.equals(boards.put(village.center().asLong(), pos.asLong()), pos.asLong())) {
            setDirty();
        }
    }

    /** Position of the village's Town Hall board, or null. */
    public BlockPos boardOf(Village village) {
        Long p = boards.get(village.center().asLong());
        return p == null ? null : BlockPos.of(p);
    }

    /** Items players have donated to the village so far; reputation derives from it. */
    public long donated(Village village) {
        return donated.getOrDefault(village.center().asLong(), 0L);
    }

    /** Reputation points lost by harming villagers. */
    public long penalty(Village village) {
        return penalty.getOrDefault(village.center().asLong(), 0L);
    }

    public void addPenalty(Village village, int points) {
        penalty.merge(village.center().asLong(), (long) points, Long::sum);
        setDirty();
    }

    /** Consecutive days the village has had no food. */
    public int hungryDays(Village village) {
        return hungry.getOrDefault(village.center().asLong(), 0);
    }

    public void setHungryDays(Village village, int days) {
        if (hungryDays(village) != days) {
            hungry.put(village.center().asLong(), days);
            setDirty();
        }
    }

    public void addDonation(Village village, int items) {
        donated.merge(village.center().asLong(), (long) items, Long::sum);
        setDirty();
    }

    /** Last day the village was checked while loaded; a village seen for the first time counts as seen today. */
    public long lastSeen(Village village, long today) {
        return lastSeen.getOrDefault(village.center().asLong(), today);
    }

    public void setLastSeen(Village village, long day) {
        lastSeen.put(village.center().asLong(), day);
        setDirty();
    }

    /** True once per Minecraft day per village. */
    public boolean dueForDailyCheck(Village village, long day) {
        Long last = lastGrowthCheck.put(village.center().asLong(), day);
        return last == null || last != day;
    }

    /** Day of the last growth; a village seen for the first time starts its clock now. */
    public long lastGrowth(Village village, long today) {
        return lastGrowth.computeIfAbsent(village.center().asLong(), k -> {
            setDirty();
            return today;
        });
    }

    public void setLastGrowth(Village village, long day) {
        lastGrowth.put(village.center().asLong(), day);
        setDirty();
    }

    /** The shared stock of a village, created empty on first use. */
    public VillageStock stockOf(Village village) {
        setDirty();
        return stocks.computeIfAbsent(village.center().asLong(), k -> new VillageStock());
    }

    /** Day a villager was first seen (set to today on first call). */
    public long bornDay(java.util.UUID id, long today) {
        Long d = born.get(id);
        if (d == null) {
            born.put(id, today);
            setDirty();
            return today;
        }
        return d;
    }

    public void forgetBorn(java.util.UUID id) {
        if (born.remove(id) != null) {
            setDirty();
        }
    }

    /** How many buildings of a blueprint the village has finished. */
    public int builtCount(Village village, String blueprint) {
        return built.getOrDefault(village.center().asLong(), java.util.Map.of()).getOrDefault(blueprint, 0);
    }

    public void addBuilt(Village village, String blueprint) {
        built.computeIfAbsent(village.center().asLong(), k -> new java.util.HashMap<>()).merge(blueprint, 1, Integer::sum);
        setDirty();
    }

    /** Buildings under construction in a village. */
    public List<io.github.gustathecreator.villagersoverhaul.building.BuildSite> buildSitesOf(Village village) {
        return buildSites.computeIfAbsent(village.center().asLong(), k -> new ArrayList<>());
    }

    /** Buildings this village finished and still has (for demolition and obsolete checks). */
    public List<io.github.gustathecreator.villagersoverhaul.building.BuildSite> finishedOf(Village village) {
        return finished.computeIfAbsent(village.center().asLong(), k -> new ArrayList<>());
    }

    public void removeBuilt(Village village, String blueprint) {
        var m = built.get(village.center().asLong());
        if (m != null) {
            m.merge(blueprint, -1, Integer::sum);
            m.values().removeIf(n -> n <= 0);
            setDirty();
        }
    }

    /** Logged explosion damage of a village, created empty on first use. */
    public DamageLog damageOf(Village village) {
        return damage.computeIfAbsent(village.center().asLong(), k -> new DamageLog());
    }

    /** Nearest village whose centre is within {@code radius} blocks (horizontally), or null. */
    public Village villageAt(BlockPos pos, int radius) {
        Village best = null;
        double bestSqr = (double) radius * radius;
        for (Village v : villages) {
            double dx = v.center().getX() - pos.getX();
            double dz = v.center().getZ() - pos.getZ();
            double d = dx * dx + dz * dz;
            if (d <= bestSqr) {
                best = v;
                bestSqr = d;
            }
        }
        return best;
    }

    /** The village {@code pos} belongs to; founds and names a new one (centred on the nearest bell) when none is near. */
    public Village villageFor(ServerLevel level, BlockPos pos) {
        Village known = villageAt(pos, VILLAGE_RADIUS);
        if (known != null) {
            return known;
        }
        BlockPos center = level.getPoiManager()
                .getInRange(h -> h.is(PoiTypes.MEETING), pos, BELL_SEARCH, PoiManager.Occupancy.ANY)
                .map(r -> r.getPos())
                .min(java.util.Comparator.comparingDouble(p -> p.distSqr(pos)))
                .orElse(pos);
        known = villageAt(center, VILLAGE_RADIUS);
        if (known != null) {
            return known;
        }
        var taken = new HashSet<String>();
        villages.forEach(v -> taken.add(v.name()));
        Village created = new Village(center.immutable(), NameGenerator.generate(center.asLong(), VillageNames.pool(), taken));
        villages.add(created);
        setDirty();
        return created;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.put("beds", write(beds));
        tag.put("sites", write(sites));
        ListTag list = new ListTag();
        for (Village v : villages) {
            CompoundTag c = new CompoundTag();
            c.putLong("center", v.center().asLong());
            c.putString("name", v.name());
            list.add(c);
        }
        tag.put("villages", list);
        CompoundTag st = new CompoundTag();
        stocks.forEach((k, v) -> st.put(Long.toString(k), v.save()));
        tag.put("stocks", st);
        CompoundTag lg = new CompoundTag();
        lastGrowth.forEach((k, v) -> lg.putLong(Long.toString(k), v));
        tag.put("lastGrowth", lg);
        CompoundTag bd = new CompoundTag();
        boards.forEach((k, v) -> bd.putLong(Long.toString(k), v));
        tag.put("boards", bd);
        CompoundTag dn = new CompoundTag();
        donated.forEach((k, v) -> dn.putLong(Long.toString(k), v));
        tag.put("donated", dn);
        CompoundTag pn = new CompoundTag();
        penalty.forEach((k, v) -> pn.putLong(Long.toString(k), v));
        tag.put("penalty", pn);
        CompoundTag bs = new CompoundTag();
        buildSites.forEach((k, v) -> {
            ListTag l = new ListTag();
            v.forEach(b -> l.add(b.save()));
            bs.put(Long.toString(k), l);
        });
        tag.put("buildSites", bs);
        CompoundTag fs = new CompoundTag();
        finished.forEach((k, v) -> {
            ListTag l = new ListTag();
            v.forEach(b -> l.add(b.save()));
            fs.put(Long.toString(k), l);
        });
        tag.put("finished", fs);
        CompoundTag hg = new CompoundTag();
        hungry.forEach((k, v) -> hg.putInt(Long.toString(k), v));
        tag.put("hungry", hg);
        CompoundTag bn = new CompoundTag();
        born.forEach((k, v) -> bn.putLong(k.toString(), v));
        tag.put("born", bn);
        CompoundTag bt = new CompoundTag();
        built.forEach((k, m) -> {
            CompoundTag one = new CompoundTag();
            m.forEach(one::putInt);
            bt.put(Long.toString(k), one);
        });
        tag.put("built", bt);
        CompoundTag ls = new CompoundTag();
        lastSeen.forEach((k, v) -> ls.putLong(Long.toString(k), v));
        tag.put("lastSeen", ls);
        CompoundTag dm = new CompoundTag();
        damage.forEach((k, v) -> dm.put(Long.toString(k), v.save()));
        tag.put("damage", dm);
        ListTag locs = new ListTag();
        for (var l : locations) {
            CompoundTag c = new CompoundTag();
            c.putString("type", l.type());
            c.putIntArray("box", new int[] {l.minX(), l.minY(), l.minZ(), l.maxX(), l.maxY(), l.maxZ()});
            locs.add(c);
        }
        tag.put("locations", locs);
        return tag;
    }

    public static VillageRegistry load(CompoundTag tag, HolderLookup.Provider registries) {
        VillageRegistry r = new VillageRegistry();
        read(tag.getList("beds", Tag.TAG_COMPOUND), r.beds);
        read(tag.getList("sites", Tag.TAG_COMPOUND), r.sites);
        for (Tag t : tag.getList("villages", Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) t;
            r.villages.add(new Village(BlockPos.of(c.getLong("center")), c.getString("name")));
        }
        for (Tag t : tag.getList("locations", Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) t;
            int[] b = c.getIntArray("box");
            r.locations.add(new io.github.gustathecreator.villagersoverhaul.location.Location(c.getString("type"), b[0], b[1], b[2], b[3], b[4], b[5]));
        }
        CompoundTag dm = tag.getCompound("damage");
        for (String k : dm.getAllKeys()) {
            r.damage.put(Long.parseLong(k), DamageLog.load(dm.getList(k, Tag.TAG_COMPOUND), registries.lookupOrThrow(net.minecraft.core.registries.Registries.BLOCK)));
        }
        CompoundTag pn = tag.getCompound("penalty");
        for (String k : pn.getAllKeys()) {
            r.penalty.put(Long.parseLong(k), pn.getLong(k));
        }
        CompoundTag bs = tag.getCompound("buildSites");
        for (String k : bs.getAllKeys()) {
            List<io.github.gustathecreator.villagersoverhaul.building.BuildSite> l = new ArrayList<>();
            for (Tag t : bs.getList(k, Tag.TAG_COMPOUND)) {
                l.add(io.github.gustathecreator.villagersoverhaul.building.BuildSite.load((CompoundTag) t));
            }
            r.buildSites.put(Long.parseLong(k), l);
        }
        CompoundTag fs = tag.getCompound("finished");
        for (String k : fs.getAllKeys()) {
            List<io.github.gustathecreator.villagersoverhaul.building.BuildSite> l = new ArrayList<>();
            for (Tag t : fs.getList(k, Tag.TAG_COMPOUND)) {
                l.add(io.github.gustathecreator.villagersoverhaul.building.BuildSite.load((CompoundTag) t));
            }
            r.finished.put(Long.parseLong(k), l);
        }
        CompoundTag bt = tag.getCompound("built");
        for (String k : bt.getAllKeys()) {
            java.util.Map<String, Integer> m = new java.util.HashMap<>();
            CompoundTag one = bt.getCompound(k);
            one.getAllKeys().forEach(n -> m.put(n, one.getInt(n)));
            r.built.put(Long.parseLong(k), m);
        }
        CompoundTag bn = tag.getCompound("born");
        for (String k : bn.getAllKeys()) {
            r.born.put(java.util.UUID.fromString(k), bn.getLong(k));
        }
        CompoundTag hg = tag.getCompound("hungry");
        for (String k : hg.getAllKeys()) {
            r.hungry.put(Long.parseLong(k), hg.getInt(k));
        }
        CompoundTag ls = tag.getCompound("lastSeen");
        for (String k : ls.getAllKeys()) {
            r.lastSeen.put(Long.parseLong(k), ls.getLong(k));
        }
        CompoundTag dn = tag.getCompound("donated");
        for (String k : dn.getAllKeys()) {
            r.donated.put(Long.parseLong(k), dn.getLong(k));
        }
        CompoundTag bd = tag.getCompound("boards");
        for (String k : bd.getAllKeys()) {
            r.boards.put(Long.parseLong(k), bd.getLong(k));
        }
        CompoundTag lg = tag.getCompound("lastGrowth");
        for (String k : lg.getAllKeys()) {
            r.lastGrowth.put(Long.parseLong(k), lg.getLong(k));
        }
        CompoundTag st = tag.getCompound("stocks");
        for (String k : st.getAllKeys()) {
            r.stocks.put(Long.parseLong(k), VillageStock.load(st.getCompound(k)));
        }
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
