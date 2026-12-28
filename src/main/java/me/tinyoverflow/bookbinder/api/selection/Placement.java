package me.tinyoverflow.bookbinder.api.selection;

/**
 * Where something with a fixed size is in the world, for example a building that the player is about to place.
 *
 * @param box what is left of it after the player has cut something off
 * @param limit all of it. As wide as it is deep before if {@code turns} is odd
 * @param turns quarter turns clockwise, as seen from above, from 0 to 3
 */
public record Placement(BlockBox box, BlockBox limit, int turns) {
    public Placement {
        if (turns < 0 || turns > 3) throw new IllegalArgumentException("There are no " + turns + " turns");
        if (!limit.contains(box.minX(), box.minY(), box.minZ()) || !limit.contains(box.maxX(), box.maxY(), box.maxZ())) throw new IllegalArgumentException(box + " is not inside of " + limit);
    }

    /** All of it, and not turned. */
    public static Placement of(BlockBox limit) { return new Placement(limit, limit, 0); }

    /** The other box has to be inside of the limit. */
    public Placement withBox(BlockBox box) { return new Placement(box, limit, turns); }

    public Placement moved(int x, int y, int z) { return new Placement(moved(box, x, y, z), moved(limit, x, y, z), turns); }

    private static BlockBox moved(BlockBox box, int x, int y, int z) {
        return new BlockBox(box.minX() + x, box.minY() + y, box.minZ() + z, box.maxX() + x, box.maxY() + y, box.maxZ() + z);
    }

    /** Turned clockwise around the middle of the box, or counterclockwise if it is negative. If the middle is between two blocks, it can end up half a block next to it. */
    public Placement turned(int quarters) {
        int by = Math.floorMod(quarters, 4);
        int middleX = box.minX() + box.maxX();
        int middleZ = box.minZ() + box.maxZ();
        return new Placement(turned(box, by, middleX, middleZ), turned(limit, by, middleX, middleZ), (turns + by) % 4);
    }

    /** @param middleX twice the middle, so that it is a whole number */
    private static BlockBox turned(BlockBox box, int by, int middleX, int middleZ) {
        int sum = Math.floorDiv(middleX + middleZ, 2);
        int apart = Math.floorDiv(middleX - middleZ, 2);
        return switch (by) {
            case 1 -> BlockBox.between(sum - box.minZ(), box.minY(), box.minX() - apart, sum - box.maxZ(), box.maxY(), box.maxX() - apart);
            case 2 -> BlockBox.between(middleX - box.minX(), box.minY(), middleZ - box.minZ(), middleX - box.maxX(), box.maxY(), middleZ - box.maxZ());
            case 3 -> BlockBox.between(box.minZ() + apart, box.minY(), sum - box.minX(), box.maxZ() + apart, box.maxY(), sum - box.maxX());
            default -> box;
        };
    }
}
