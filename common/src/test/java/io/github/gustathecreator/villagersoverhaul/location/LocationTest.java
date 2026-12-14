package io.github.gustathecreator.villagersoverhaul.location;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class LocationTest {
    @Test
    void cornersInAnyOrder() {
        var l = Location.of("park", 10, 5, 10, 0, 0, 0);
        assertTrue(l.contains(5, 2, 5));
        assertTrue(l.contains(10, 5, 10));
        assertFalse(l.contains(11, 2, 5));
        assertFalse(l.contains(5, 6, 5));
    }

    @Test
    void pickIsStableAndEmptyIsNull() {
        assertNull(Destinations.pick(List.of(), 1));
        var a = Location.of("market", 0, 0, 0, 0, 0, 0);
        var b = Location.of("park", 9, 0, 9, 9, 0, 9);
        assertEquals(Destinations.pick(List.of(a, b), 42), Destinations.pick(List.of(a, b), 42));
    }

    @Test
    void bothDestinationsGetChosenOverManyDays() {
        var a = Location.of("market", 0, 0, 0, 0, 0, 0);
        var b = Location.of("park", 9, 0, 9, 9, 0, 9);
        var seen = new java.util.HashSet<Location>();
        for (long day = 0; day < 50; day++) {
            seen.add(Destinations.pick(List.of(a, b), day));
        }
        assertEquals(2, seen.size());
    }
}
