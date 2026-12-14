package io.github.gustathecreator.villagersoverhaul.location;

import java.util.List;
import java.util.Map;
import java.util.Random;

/** Picks where a villager spends a free period: a weighted choice among locations, stable per seed. Pure. */
public final class Destinations {
    /** Provisional weights per location type; unknown types weigh 1. */
    public static final Map<String, Integer> WEIGHTS = Map.of("market", 3, "town_square", 3, "park", 2, "tavern", 2);

    private Destinations() {}

    /** The chosen location or null when there are none. Same seed and candidates always give the same answer. */
    public static Location pick(List<Location> candidates, long seed) {
        if (candidates.isEmpty()) {
            return null;
        }
        int total = candidates.stream().mapToInt(l -> WEIGHTS.getOrDefault(l.type(), 1)).sum();
        int roll = new Random(seed).nextInt(total);
        for (Location l : candidates) {
            roll -= WEIGHTS.getOrDefault(l.type(), 1);
            if (roll < 0) {
                return l;
            }
        }
        throw new IllegalStateException("unreachable");
    }
}
