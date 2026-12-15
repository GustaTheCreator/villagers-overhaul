package io.github.gustathecreator.villagersoverhaul.identity;

import java.util.List;
import java.util.Random;
import java.util.Set;

/** Pure, deterministic name picker. No Minecraft types, so it is unit-testable. */
public final class NameGenerator {
    private NameGenerator() {}

    /**
     * Picks a name from {@code pool} using {@code seed}; same seed and same taken set give the same name.
     * If the pool is exhausted, a numeric suffix keeps names unique ("Anna II", "Anna III"...).
     */
    public static String generate(long seed, List<String> pool, Set<String> taken) {
        if (pool.isEmpty()) {
            throw new IllegalArgumentException("name pool is empty");
        }
        int start = new Random(seed).nextInt(pool.size());
        for (int i = 0; i < pool.size(); i++) {
            String name = pool.get((start + i) % pool.size());
            if (!taken.contains(name)) {
                return name;
            }
        }
        String base = pool.get(start);
        for (int n = 2; ; n++) {
            String name = base + " " + toRoman(n);
            if (!taken.contains(name)) {
                return name;
            }
        }
    }

    /** Name culture for a biome id path: "arid", "tropical" or "" (the default pool, names.json). Pure. */
    public static String culture(String biomePath) {
        if (biomePath.contains("desert") || biomePath.contains("badlands") || biomePath.contains("savanna")) {
            return "arid";
        }
        if (biomePath.contains("jungle") || biomePath.contains("mangrove") || biomePath.contains("swamp") || biomePath.contains("beach")) {
            return "tropical";
        }
        return "";
    }

    private static String toRoman(int n) {
        int[] v = {1000, 900, 500, 400, 100, 90, 50, 40, 10, 9, 5, 4, 1};
        String[] s = {"M", "CM", "D", "CD", "C", "XC", "L", "XL", "X", "IX", "V", "IV", "I"};
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < v.length; i++) {
            while (n >= v[i]) {
                sb.append(s[i]);
                n -= v[i];
            }
        }
        return sb.toString();
    }
}
