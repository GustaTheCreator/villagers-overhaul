package io.github.gustathecreator.villagersoverhaul.village;

import java.util.ArrayList;
import java.util.List;

/**
 * Pure rules that find what a run-down house lacks, starting from a bed in it: a missing wall (a wall that
 * stops while its neighbours go on), a hole in a wall, or a missing roof. Returns the cells to fill; the caller places blocks.
 * Limits: rectangular rooms only; a one or two block opening at floor level is treated as a doorway and left alone.
 */
public final class Renovation {
    /** Whether the block at x,y,z blocks movement (wall, window, door, anything solid). */
    public interface Solid {
        boolean at(int x, int y, int z);
    }

    public static final int REACH = 5;
    public static final int MAX_FILL = 120;
    /** Largest distance between two opposite walls that still counts as a house. */
    public static final int MAX_SPAN = 9;
    private static final int[][] DIRS = {{0, -1}, {0, 1}, {-1, 0}, {1, 0}};

    private Renovation() {}

    /** Distance to the first solid block from x,y,z going (dx,dz), or 0 when none within REACH. */
    static int dist(Solid s, int x, int y, int z, int dx, int dz) {
        for (int d = 1; d <= REACH; d++) {
            if (s.at(x + dx * d, y, z + dz * d)) {
                return d;
            }
        }
        return 0;
    }

    /** Cells {x, y, z} to fill for the house around the bed at bx,by,bz (feet level); empty when it is fine or not a house. */
    public static List<int[]> holes(Solid s, int bx, int by, int bz) {
        int[] d = new int[4];
        int walled = 0;
        int open = -1;
        for (int i = 0; i < 4; i++) {
            d[i] = dist(s, bx, by + 2, bz, DIRS[i][0], DIRS[i][1]);
            if (d[i] > 0) {
                walled++;
            } else {
                open = i;
            }
        }
        if (walled < 3) {
            return List.of(); // outdoors, or more than a wall gone: not ours to guess
        }
        if (!s.at(bx, by - 1, bz)) {
            return List.of(); // no floor under the bed
        }
        List<int[]> out = new ArrayList<>();
        if (walled == 3) {
            int[] plane = missingPlane(s, bx, by, bz, d, open);
            if (plane == null) {
                return List.of();
            }
            d[open] = plane[0];
            int height = wallHeight(s, bx, by, bz, d, roofY(s, bx, by, bz));
            addPlane(s, out, bx, by, bz, d, open, height, true);
            return out;
        }
        if (d[0] + d[1] > MAX_SPAN || d[2] + d[3] > MAX_SPAN) {
            return List.of(); // a yard or a hall, not a house
        }
        int roofY = roofY(s, bx, by, bz);
        int height = wallHeight(s, bx, by, bz, d, roofY);
        for (int i = 0; i < 4; i++) {
            addPlane(s, out, bx, by, bz, d, i, height, false);
        }
        // roof: nothing solid above the bed column and the wall tops are open to the sky
        if (roofY < 0) {
            for (int x = bx - d[2] + 1; x <= bx + d[3] - 1; x++) {
                for (int z = bz - d[0] + 1; z <= bz + d[1] - 1; z++) {
                    if (!s.at(x, by + height, z)) {
                        out.add(new int[] {x, by + height, z});
                    }
                }
            }
        }
        return out.size() > MAX_FILL ? List.of() : out;
    }

    /** For three walls: how far the open side's plane lies (distance along that direction): the last row the side walls reach. */
    private static int[] missingPlane(Solid s, int bx, int by, int bz, int[] d, int open) {
        int ox = DIRS[open][0];
        int oz = DIRS[open][1];
        int[] side = open < 2 ? new int[] {2, 3} : new int[] {0, 1};
        int last = 0;
        for (int k = 1; k <= REACH; k++) {
            boolean a = dist(s, bx + ox * k, by + 2, bz + oz * k, DIRS[side[0]][0], DIRS[side[0]][1]) > 0;
            boolean b = dist(s, bx + ox * k, by + 2, bz + oz * k, DIRS[side[1]][0], DIRS[side[1]][1]) > 0;
            if (!a || !b) {
                break;
            }
            last = k;
        }
        return last == 0 ? null : new int[] {last}; // the side walls end in the corner row, which is where the missing wall belongs
    }

    /** Y of the first solid block above the bed column (the roof), or -1 when open to the sky. */
    private static int roofY(Solid s, int bx, int by, int bz) {
        for (int y = by + 3; y <= by + 8; y++) {
            if (s.at(bx, y, bz)) {
                return y;
            }
        }
        return -1;
    }

    /** Wall height above the floor: up to the roof when there is one, else the tallest solid column (up to 6) beside the bed. */
    private static int wallHeight(Solid s, int bx, int by, int bz, int[] d, int roofY) {
        if (roofY >= 0) {
            return roofY - by;
        }
        int best = 2;
        for (int i = 0; i < 4; i++) {
            if (d[i] == 0) {
                continue;
            }
            int wx = bx + DIRS[i][0] * d[i];
            int wz = bz + DIRS[i][1] * d[i];
            int h = 0;
            while (h < 6 && s.at(wx, by + h, wz)) {
                h++;
            }
            best = Math.max(best, h);
        }
        return best;
    }

    /** Adds the air cells of one wall plane inside the room's span, unless they only look like a doorway. */
    private static void addPlane(Solid s, List<int[]> out, int bx, int by, int bz, int[] d, int dir, int height, boolean force) {
        int dx = DIRS[dir][0];
        int dz = DIRS[dir][1];
        int lo = dx == 0 ? bx - d[2] + 1 : bz - d[0] + 1;
        int hi = dx == 0 ? bx + d[3] - 1 : bz + d[1] - 1;
        List<int[]> cells = new ArrayList<>();
        for (int l = lo; l <= hi; l++) {
            for (int y = by; y < by + height; y++) {
                int x = dx == 0 ? l : bx + dx * d[dir];
                int z = dx == 0 ? bz + dz * d[dir] : l;
                if (!s.at(x, y, z)) {
                    cells.add(new int[] {x, y, z});
                }
            }
        }
        boolean doorway = !force && cells.size() <= 2 && cells.stream().allMatch(c -> c[1] - by <= 1);
        if (!doorway) {
            out.addAll(cells);
        }
    }
}
