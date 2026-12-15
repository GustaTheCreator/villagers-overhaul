package io.github.gustathecreator.villagersoverhaul.building;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;

/** A building under construction: which blueprint, where, in which biome style, and how many steps are done. */
public final class BuildSite {
    public final String blueprint;
    public final BlockPos origin;
    public final String style;
    public int progress;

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
        return c;
    }

    public static BuildSite load(CompoundTag c) {
        return new BuildSite(c.getString("blueprint"), BlockPos.of(c.getLong("origin")), c.getString("style"), c.getInt("progress"));
    }
}
