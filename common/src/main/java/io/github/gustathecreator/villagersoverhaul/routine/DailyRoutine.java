package io.github.gustathecreator.villagersoverhaul.routine;

/** The villager day, in Minecraft day ticks. Matches the vanilla schedule windows. Pure, unit-tested. */
public enum DailyRoutine {
    BREAKFAST(0, 2000),
    WORK(2000, 9000),
    SOCIALISE(9000, 11000),
    DINNER(11000, 12000),
    SLEEP(12000, 24000);

    public static final int DAY_LENGTH = 24000;

    private final int from;
    private final int to;

    DailyRoutine(int from, int to) {
        this.from = from;
        this.to = to;
    }

    public static DailyRoutine at(long dayTime) {
        int t = (int) Math.floorMod(dayTime, (long) DAY_LENGTH);
        for (DailyRoutine p : values()) {
            if (t >= p.from && t < p.to) {
                return p;
            }
        }
        throw new IllegalStateException("unreachable: " + t);
    }

    public boolean isMeal() {
        return this == BREAKFAST || this == DINNER;
    }
}
