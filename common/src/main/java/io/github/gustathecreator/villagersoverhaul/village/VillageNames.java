package io.github.gustathecreator.villagersoverhaul.village;

import java.util.ArrayList;
import java.util.List;

/** Pure pool of village names: every prefix with every suffix ("Oakvale", "Ravenford"...). */
public final class VillageNames {
    private static final String[] PREFIX = {"Oak", "Stone", "River", "Ash", "Elm", "Fox", "Mill", "Frost", "Hollow", "Wolf",
            "Raven", "Gold", "Birch", "Clay", "Dun", "Heath", "Iron", "Lark", "Moss", "Thorn"};
    private static final String[] SUFFIX = {"vale", "ford", "brook", "haven", "wick", "stead", "field", "mere", "ton", "dale"};

    private VillageNames() {}

    public static List<String> pool() {
        List<String> pool = new ArrayList<>();
        for (String p : PREFIX) {
            for (String s : SUFFIX) {
                pool.add(p + s);
            }
        }
        return pool;
    }
}
