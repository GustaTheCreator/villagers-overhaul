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

    public static final int REST_GATHER_FROM = 4000;
    public static final int REST_GATHER_TO = 11000;

    /** True on the last day of the week; weeks shorter than 2 days never rest. */
    public static boolean isRestDay(long dayTime, int daysPerWeek) {
        return daysPerWeek >= 2 && Math.floorMod(Math.floorDiv(dayTime, (long) DailyRoutine.DAY_LENGTH), (long) daysPerWeek) == daysPerWeek - 1;
    }

    /** True while villagers should walk to the gathering place on a rest day. */
    public static boolean gathering(long dayTime, int daysPerWeek) {
        int t = (int) Math.floorMod(dayTime, (long) DailyRoutine.DAY_LENGTH);
        return isRestDay(dayTime, daysPerWeek) && t >= REST_GATHER_FROM && t < REST_GATHER_TO;
    }

    public boolean isMeal() {
        return this == BREAKFAST || this == DINNER;
    }
}
