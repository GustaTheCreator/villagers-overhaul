package io.github.gustathecreator.villagersoverhaul.location;

/** A marked box-shaped area with a type id such as "market" or "park". Plain ints so it stays unit-testable. */
public record Location(String type, int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
    public static final java.util.List<String> TYPES = java.util.List.of("market", "park", "tavern", "town_square");

    /** Corners may be given in any order. */
    public static Location of(String type, int x1, int y1, int z1, int x2, int y2, int z2) {
        return new Location(type, Math.min(x1, x2), Math.min(y1, y2), Math.min(z1, z2),
                Math.max(x1, x2), Math.max(y1, y2), Math.max(z1, z2));
    }

    public boolean contains(int x, int y, int z) {
        return x >= minX && x <= maxX && y >= minY && y <= maxY && z >= minZ && z <= maxZ;
    }

    public int centerX() {
        return (minX + maxX) / 2;
    }

    public int centerZ() {
        return (minZ + maxZ) / 2;
    }
}
