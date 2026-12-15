package io.github.gustathecreator.villagersoverhaul.board;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.gustathecreator.villagersoverhaul.board.BoardInfo.Line;
import io.github.gustathecreator.villagersoverhaul.board.BoardInfo.Metrics;
import io.github.gustathecreator.villagersoverhaul.board.BoardInfo.Surplus;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class BoardInfoTest {
    private static Metrics metrics(List<String> queue, Map<String, Integer> professions, int population, int beds, int golems, int damage) {
        return new Metrics(queue, professions, 0, new Surplus(0, 0), 0, population, beds, golems, damage);
    }

    private static List<String> keys(List<Line> lines) {
        return lines.stream().map(Line::key).toList();
    }

    @Test
    void emptyVillageShowsEmptyStateWithoutDividing() { // #239
        var lines = BoardInfo.lines(metrics(List.of(), Map.of(), 0, 0, 0, 0));
        assertFalse(lines.isEmpty());
        assertTrue(keys(lines).contains("no_villagers"));
        assertFalse(keys(lines).contains("comfort"));
        assertFalse(keys(lines).contains("professions"));
        assertEquals("security", lines.get(lines.size() - 1).key());
    }

    @Test
    void longQueueTruncatesToSlotsPlusMore() { // #241
        var queue = new java.util.ArrayList<String>();
        for (int i = 0; i < 10; i++) {
            queue.add("hut " + i + "%");
        }
        var lines = BoardInfo.lines(metrics(queue, Map.of("farmer", 1), 1, 1, 0, 0));
        assertEquals(List.of("project", "queue", "queue", "more"), keys(lines).subList(0, 4));
        assertEquals(List.of(7), lines.get(3).args());
        assertEquals(List.of(2, "hut 1%"), lines.get(1).args());
    }

    @Test
    void emptyQueueSaysNoProject() {
        var lines = BoardInfo.lines(metrics(List.of(), Map.of("farmer", 2), 2, 2, 0, 0));
        assertEquals("no_project", lines.get(0).key());
    }

    @Test
    void professionsSortedAndCapped() {
        var counts = Map.of("farmer", 5, "cleric", 3, "smith", 3, "mason", 2, "shepherd", 1, "butcher", 1);
        var lines = BoardInfo.lines(metrics(List.of("hut 10%"), counts, 15, 15, 0, 0));
        Line prof = lines.stream().filter(l -> l.key().equals("professions")).findFirst().orElseThrow();
        assertEquals(List.of("farmer 5, cleric 3, smith 3, mason 2"), prof.args());
        Line more = lines.stream().filter(l -> l.key().equals("more")).findFirst().orElseThrow();
        assertEquals(List.of(2), more.args());
    }

    @Test
    void comfortIsCappedAt100() {
        var lines = BoardInfo.lines(metrics(List.of("hut 10%"), Map.of("farmer", 4), 4, 10, 0, 0));
        assertEquals(List.of("100%"), lines.stream().filter(l -> l.key().equals("comfort")).findFirst().orElseThrow().args());
        var half = BoardInfo.lines(metrics(List.of("hut 10%"), Map.of("farmer", 4), 4, 2, 0, 0));
        assertEquals(List.of("50%"), half.stream().filter(l -> l.key().equals("comfort")).findFirst().orElseThrow().args());
    }

    @Test
    void securityIsGolemsMinusDamageNeverNegative() {
        var lines = BoardInfo.lines(metrics(List.of("hut 10%"), Map.of("farmer", 1), 1, 1, 1, 5));
        assertEquals(List.of(0, 1, 5), lines.get(lines.size() - 1).args());
        var ok = BoardInfo.lines(metrics(List.of("hut 10%"), Map.of("farmer", 1), 1, 1, 3, 1));
        assertEquals(List.of(2, 3, 1), ok.get(ok.size() - 1).args());
    }

    @Test
    void cyclesEachLineForCycleTicksAndWraps() {
        var lines = List.of(new Line("a", List.of()), new Line("b", List.of()), new Line("c", List.of()));
        assertEquals("a", BoardInfo.current(lines, 0).key());
        assertEquals("a", BoardInfo.current(lines, BoardInfo.CYCLE_TICKS - 1).key());
        assertEquals("b", BoardInfo.current(lines, BoardInfo.CYCLE_TICKS).key());
        assertEquals("a", BoardInfo.current(lines, 3L * BoardInfo.CYCLE_TICKS).key());
        assertEquals("c", BoardInfo.current(lines, -BoardInfo.CYCLE_TICKS).key());
    }

    @Test
    void surplusCountsOnlyWhatIsAboveDemandAndGroupsFood() {
        var stock = Map.of("minecraft:bread", 10, "minecraft:carrot", 6, "minecraft:oak_planks", 3, "minecraft:stone", 0);
        var demand = Map.of("minecraft:oak_planks", 5, "minecraft:bread", 8); // food demand is keyed by the first food item
        Surplus s = BoardInfo.surplus(stock, demand);
        assertEquals(8, s.items()); // food: 16 - 8, planks short, stone empty
        assertEquals(1, s.kinds());
        assertEquals(0, BoardInfo.surplus(Map.of(), demand).items());
    }

    @Test
    void totalSumsPositiveCounts() {
        assertEquals(12, BoardInfo.total(Map.of("minecraft:stone", 10, "minecraft:dirt", 2, "minecraft:air", -1)));
    }

    @Test
    void noSurplusAndNoPathsReadAsEmptyStates() {
        var lines = BoardInfo.lines(new Metrics(List.of("hut 10%"), Map.of("farmer", 1), 0, new Surplus(0, 0), 0, 1, 1, 0, 0));
        assertTrue(keys(lines).contains("routes_none"));
        assertTrue(keys(lines).contains("surplus_none"));
    }
}
