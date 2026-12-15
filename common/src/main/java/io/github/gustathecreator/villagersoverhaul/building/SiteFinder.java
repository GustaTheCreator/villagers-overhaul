package io.github.gustathecreator.villagersoverhaul.building;

import java.util.ArrayList;
import java.util.List;

/** Pure helpers for choosing where a new building goes: candidate corners around a centre, and flatness. */
public final class SiteFinder {
    public static final int FIRST_RING = 12;
    public static final int RING_STEP = 8;
    public static final int RINGS = 4;
    public static final int MAX_SLOPE = 2;
    /** Largest height difference across a footprint that levelling (cut and fill) still copes with. */
    public static final int MAX_LEVELLED = 4;

    private SiteFinder() {}

    /** Candidate corners, nearest rings first, 8 directions per ring. */
    public static List<int[]> candidates(int cx, int cz) {
        List<int[]> out = new ArrayList<>();
        for (int ring = 0; ring < RINGS; ring++) {
            int d = FIRST_RING + ring * RING_STEP;
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    if (dx != 0 || dz != 0) {
                        out.add(new int[] {cx + dx * d, cz + dz * d});
                    }
                }
            }
        }
        return out;
    }

    /** True when the highest and lowest sampled surface differ by at most MAX_SLOPE. */
    public static boolean flat(int... heights) {
        return flatWithin(MAX_SLOPE, heights);
    }

    /** True when the highest and lowest sampled surface differ by at most {@code max}. */
    public static boolean flatWithin(int max, int... heights) {
        int lo = Integer.MAX_VALUE;
        int hi = Integer.MIN_VALUE;
        for (int h : heights) {
            lo = Math.min(lo, h);
            hi = Math.max(hi, h);
        }
        return heights.length > 0 && hi - lo <= max;
    }

    /** True when two footprints (corner + size) overlap or touch within a one-block margin. */
    public static boolean overlaps(int ax, int az, int aw, int ad, int bx, int bz, int bw, int bd) {
        return ax - 1 < bx + bw && bx - 1 < ax + aw && az - 1 < bz + bd && bz - 1 < az + ad;
    }

    /** Clockwise quarter turns so a blueprint whose front is south (+z) faces direction dx,dz (to the road). */
    public static int quarterTurns(int dx, int dz) {
        if (Math.abs(dz) >= Math.abs(dx)) {
            return dz >= 0 ? 0 : 2;
        }
        return dx < 0 ? 1 : 3;
    }

    /** Offset x,z inside a w by d footprint after q clockwise quarter turns. */
    public static int[] rotate(int x, int z, int w, int d, int q) {
        return switch (q & 3) {
            case 1 -> new int[] {d - 1 - z, x};
            case 2 -> new int[] {w - 1 - x, d - 1 - z};
            case 3 -> new int[] {z, w - 1 - x};
            default -> new int[] {x, z};
        };
    }
}
