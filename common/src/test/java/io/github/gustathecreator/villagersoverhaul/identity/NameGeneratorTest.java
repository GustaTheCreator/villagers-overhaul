package io.github.gustathecreator.villagersoverhaul.identity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class NameGeneratorTest {
    private static final List<String> POOL = List.of("Anna", "Bruno", "Clara");

    @Test
    void sameSeedSameName() {
        assertEquals(NameGenerator.generate(42, POOL, Set.of()), NameGenerator.generate(42, POOL, Set.of()));
    }

    @Test
    void noDuplicatesWithinPool() {
        Set<String> taken = new HashSet<>();
        for (int i = 0; i < POOL.size(); i++) {
            assertFalse(!taken.add(NameGenerator.generate(7, POOL, taken)));
        }
    }

    @Test
    void exhaustedPoolGetsRomanSuffixAndStaysUnique() {
        Set<String> taken = new HashSet<>(POOL);
        for (int i = 0; i < 5; i++) {
            assertFalse(!taken.add(NameGenerator.generate(7, POOL, taken)));
        }
        assertEquals(8, taken.size());
    }

    @Test
    void emptyPoolRejected() {
        assertThrows(IllegalArgumentException.class, () -> NameGenerator.generate(1, List.of(), Set.of()));
    }

    @Test
    void cultureFollowsBiome() {
        assertEquals("arid", NameGenerator.culture("desert"));
        assertEquals("tropical", NameGenerator.culture("sparse_jungle"));
        assertEquals("", NameGenerator.culture("plains"));
    }
}
