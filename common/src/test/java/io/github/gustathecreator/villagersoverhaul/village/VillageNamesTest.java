package io.github.gustathecreator.villagersoverhaul.village;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.gustathecreator.villagersoverhaul.identity.NameGenerator;
import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class VillageNamesTest {
    @Test
    void poolHasUniqueNames() {
        var pool = VillageNames.pool();
        assertEquals(pool.size(), new HashSet<>(pool).size());
        assertTrue(pool.contains("Oakvale"));
    }

    @Test
    void sameSeedSameName_takenNamesAreAvoided() {
        var pool = VillageNames.pool();
        String a = NameGenerator.generate(42, pool, Set.of());
        assertEquals(a, NameGenerator.generate(42, pool, Set.of()));
        assertNotEquals(a, NameGenerator.generate(42, pool, Set.of(a)));
    }
}
