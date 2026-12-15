package io.github.gustathecreator.villagersoverhaul.work;

/** Pure rules for the work-effect settings. */
public final class WorkFilter {
    private WorkFilter() {}

    /** Particle count after the percentage setting; at least 1 while the percentage is above 0. */
    public static int scaled(int count, int percent) {
        return percent <= 0 ? 0 : Math.max(1, count * Math.min(percent, 100) / 100);
    }

    /** True when {@code path} (e.g. "butcher") is in the comma separated list. */
    public static boolean inList(String list, String path) {
        for (String part : list.split(",")) {
            if (part.trim().equalsIgnoreCase(path)) {
                return true;
            }
        }
        return false;
    }
}
