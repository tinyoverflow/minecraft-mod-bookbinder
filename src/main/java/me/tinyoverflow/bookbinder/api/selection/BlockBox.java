package me.tinyoverflow.bookbinder.api.selection;

/** Blocks between two corners, both of them included. */
public record BlockBox(int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
    /** In any order. */
    public static BlockBox between(int ax, int ay, int az, int bx, int by, int bz) {
        return new BlockBox(Math.min(ax, bx), Math.min(ay, by), Math.min(az, bz), Math.max(ax, bx), Math.max(ay, by), Math.max(az, bz));
    }

    public int width() { return maxX - minX + 1; }
    public int height() { return maxY - minY + 1; }
    public int depth() { return maxZ - minZ + 1; }

    public boolean contains(int x, int y, int z) {
        return x >= minX && x <= maxX && y >= minY && y <= maxY && z >= minZ && z <= maxZ;
    }
}
