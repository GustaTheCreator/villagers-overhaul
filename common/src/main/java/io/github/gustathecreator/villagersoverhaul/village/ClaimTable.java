package io.github.gustathecreator.villagersoverhaul.village;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Pure map of position (BlockPos.asLong) to owner. One table for beds, one for job sites. */
public final class ClaimTable {
    private final Map<Long, UUID> owners = new HashMap<>();

    /** Claims pos for owner. False if another owner holds it; true if free or already theirs. */
    public boolean claim(long pos, UUID owner) {
        UUID current = owners.putIfAbsent(pos, owner);
        return current == null || current.equals(owner);
    }

    public void clear() {
        owners.clear();
    }

    public void release(long pos) {
        owners.remove(pos);
    }

    /** Frees everything the owner holds (death, profession loss). */
    public void releaseAll(UUID owner) {
        owners.values().removeIf(owner::equals);
    }

    public UUID ownerOf(long pos) {
        return owners.get(pos);
    }

    public List<Long> ownedBy(UUID owner) {
        return owners.entrySet().stream().filter(e -> e.getValue().equals(owner)).map(Map.Entry::getKey).toList();
    }

    public boolean isFree(long pos) {
        return !owners.containsKey(pos);
    }

    public List<Map.Entry<Long, UUID>> entries() {
        return List.copyOf(owners.entrySet());
    }
}
