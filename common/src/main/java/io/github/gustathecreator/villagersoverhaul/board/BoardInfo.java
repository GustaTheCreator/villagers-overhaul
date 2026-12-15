package io.github.gustathecreator.villagersoverhaul.board;

import io.github.gustathecreator.villagersoverhaul.village.VillageNeeds;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The extra lines of the board's sixth stat slot, which cycles through them. Pure: the board gathers the numbers, this
 * class decides the lines, their order and their truncation. A line is a lang key under {@code villagers_overhaul.board.}
 * plus its arguments, so the text stays in the lang files.
 */
public final class BoardInfo {
    /** Game ticks one line stays on the board before the next one. */
    public static final int CYCLE_TICKS = 100;
    /** Project queue lines shown; the rest collapse into one "+N more" line. */
    public static final int QUEUE_SHOWN = 3;
    /** Profession counts shown, most common first; the rest collapse into one "+N more" line. */
    public static final int PROFESSIONS_SHOWN = 4;

    /** A board line: lang key and format arguments. */
    public record Line(String key, List<Object> args) {
        public Line {
            args = List.copyOf(args);
        }
    }

    /**
     * The numbers the lines are made of.
     * @param queue status of each build site, in the order they are worked on
     * @param professions villagers per profession
     * @param pathBlocks path blocks near the board
     * @param surplus stock above demand (see {@link #surplus})
     * @param stockItems all items in the village stock
     * @param golems iron golems of the village
     * @param damage explosion damage not repaired yet
     */
    public record Metrics(List<String> queue, Map<String, Integer> professions, int pathBlocks, Surplus surplus, int stockItems,
            int population, int beds, int golems, int damage) {}

    /** Stock above demand: how many items and how many kinds of item are in excess. */
    public record Surplus(int items, int kinds) {}

    private BoardInfo() {}

    /** Every extra line, in cycle order. Never empty. */
    public static List<Line> lines(Metrics m) {
        var out = new ArrayList<Line>();
        var queue = m.queue();
        if (queue.isEmpty()) {
            out.add(new Line("no_project", List.of()));
        }
        for (int i = 0; i < Math.min(QUEUE_SHOWN, queue.size()); i++) {
            out.add(i == 0 ? new Line("project", List.of(queue.get(0))) : new Line("queue", List.of(i + 1, queue.get(i))));
        }
        if (queue.size() > QUEUE_SHOWN) {
            out.add(new Line("more", List.of(queue.size() - QUEUE_SHOWN)));
        }
        if (m.population() <= 0) {
            out.add(new Line("no_villagers", List.of()));
        } else {
            var sorted = m.professions().entrySet().stream()
                    .filter(e -> e.getValue() > 0)
                    .sorted(Map.Entry.<String, Integer>comparingByValue().reversed().thenComparing(Map.Entry.<String, Integer>comparingByKey()))
                    .toList();
            var shown = new ArrayList<String>();
            for (var e : sorted.subList(0, Math.min(PROFESSIONS_SHOWN, sorted.size()))) {
                shown.add(e.getKey() + " " + e.getValue());
            }
            if (!shown.isEmpty()) {
                out.add(new Line("professions", List.of(String.join(", ", shown))));
            }
            if (sorted.size() > PROFESSIONS_SHOWN) {
                out.add(new Line("more", List.of(sorted.size() - PROFESSIONS_SHOWN)));
            }
            int housed = Math.min(m.beds(), m.population()) * 100 / m.population(); // share of villagers with a bed, at most 100
            out.add(new Line("comfort", List.of(housed + "%")));
        }
        out.add(m.pathBlocks() == 0 ? new Line("routes_none", List.of()) : new Line("routes", List.of(m.pathBlocks())));
        out.add(m.surplus().kinds() == 0
                ? new Line("surplus_none", List.of())
                : new Line("surplus", List.of(m.surplus().items(), m.surplus().kinds())));
        out.add(new Line("wealth", List.of(m.stockItems())));
        out.add(new Line("security", List.of(Math.max(0, m.golems() - m.damage()), m.golems(), m.damage())));
        return out;
    }

    /** The line on the board at this game time: each line stays {@link #CYCLE_TICKS} ticks. */
    public static Line current(List<Line> lines, long gameTime) {
        return lines.get((int) Math.floorMod(gameTime / CYCLE_TICKS, (long) lines.size()));
    }

    /**
     * Surplus of the stock above demand. Food counts as one kind: any food item is stock of the first food in
     * {@link VillageNeeds#FOOD}, so the demand for food goes in under that key. Items at zero or below are ignored.
     */
    public static Surplus surplus(Map<String, Integer> stock, Map<String, Integer> demand) {
        Map<String, Integer> have = grouped(stock);
        Map<String, Integer> want = grouped(demand);
        int items = 0;
        int kinds = 0;
        for (var e : have.entrySet()) {
            int extra = e.getValue() - want.getOrDefault(e.getKey(), 0);
            if (extra > 0) {
                items += extra;
                kinds++;
            }
        }
        return new Surplus(items, kinds);
    }

    /** Total of all positive counts. */
    public static int total(Map<String, Integer> stock) {
        return stock.values().stream().filter(n -> n > 0).mapToInt(Integer::intValue).sum();
    }

    private static Map<String, Integer> grouped(Map<String, Integer> counts) {
        var out = new HashMap<String, Integer>();
        counts.forEach((item, n) -> {
            if (n > 0) {
                out.merge(VillageNeeds.FOOD.contains(item) ? VillageNeeds.FOOD.get(0) : item, n, Integer::sum);
            }
        });
        return out;
    }
}
