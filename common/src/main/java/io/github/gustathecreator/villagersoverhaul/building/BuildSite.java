package io.github.gustathecreator.villagersoverhaul.building;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;

/** A building under construction: which blueprint, where, in which biome style, and how many steps are done. */
public final class BuildSite {
    public final String blueprint;
    public final BlockPos origin;
    public final String style;
    public int progress;
    /** Clockwise quarter turns; the blueprint front (south) is turned toward the road. */
    public int rotation;
    /** Steps that cost an item when placed (so demolition refunds exactly those). */
    public final java.util.BitSet paid = new java.util.BitSet();
    /** Days in a row a finished building had nobody sleeping in it. */
    public int emptyDays;

    public BuildSite(String blueprint, BlockPos origin, String style, int progress) {
        this.blueprint = blueprint;
        this.origin = origin;
        this.style = style;
        this.progress = progress;
    }

    public CompoundTag save() {
        CompoundTag c = new CompoundTag();
        c.putString("blueprint", blueprint);
        c.putLong("origin", origin.asLong());
        c.putString("style", style);
        c.putInt("progress", progress);
        c.putInt("rotation", rotation);
        c.putLongArray("paid", paid.toLongArray());
        c.putInt("emptyDays", emptyDays);
        return c;
    }

    public static BuildSite load(CompoundTag c) {
        BuildSite s = new BuildSite(c.getString("blueprint"), BlockPos.of(c.getLong("origin")), c.getString("style"), c.getInt("progress"));
        s.rotation = c.getInt("rotation");
        s.paid.or(java.util.BitSet.valueOf(c.getLongArray("paid")));
        s.emptyDays = c.getInt("emptyDays");
        return s;
    }
}
