package io.github.gustathecreator.villagersoverhaul.village;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderGetter;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.state.BlockState;

/** What was blown up in one village, so it can be rebuilt. Capped so a huge crater cannot grow the save. */
public final class DamageLog {
    public static final int MAX = 2000;
    private final Map<Long, BlockState> blocks = new LinkedHashMap<>();

    /** Records a destroyed block; ignores blocks that cannot be paid for (no item) or hold contents (block entities, except beds). */
    public void record(BlockPos pos, BlockState state) {
        if (blocks.size() >= MAX || state.isAir() || !state.getFluidState().isEmpty()
                || (state.getBlock() instanceof EntityBlock && !(state.getBlock() instanceof net.minecraft.world.level.block.BedBlock)) || state.getBlock().asItem() == Items.AIR) {
            return;
        }
        blocks.putIfAbsent(pos.asLong(), state);
    }

    public int size() {
        return blocks.size();
    }

    public void forget(BlockPos pos) {
        blocks.remove(pos.asLong());
    }

    /** Damaged positions, lowest first so walls are rebuilt before what rests on them. */
    public List<BlockPos> lowestFirst() {
        List<BlockPos> list = new ArrayList<>();
        blocks.keySet().forEach(k -> list.add(BlockPos.of(k)));
        list.sort(java.util.Comparator.comparingInt(BlockPos::getY));
        return list;
    }

    public BlockState stateAt(BlockPos pos) {
        return blocks.get(pos.asLong());
    }

    public ListTag save() {
        ListTag list = new ListTag();
        blocks.forEach((k, s) -> {
            CompoundTag c = new CompoundTag();
            c.putLong("pos", k);
            c.put("state", NbtUtils.writeBlockState(s));
            list.add(c);
        });
        return list;
    }

    public static DamageLog load(ListTag list, HolderGetter<Block> blockLookup) {
        DamageLog log = new DamageLog();
        for (Tag t : list) {
            CompoundTag c = (CompoundTag) t;
            log.blocks.put(c.getLong("pos"), NbtUtils.readBlockState(blockLookup, c.getCompound("state")));
        }
        return log;
    }
}
