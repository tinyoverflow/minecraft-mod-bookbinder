package me.tinyoverflow.bookbinder.internal.selection;

import java.util.ArrayList;
import java.util.List;
import me.tinyoverflow.bookbinder.api.selection.BlockBox;
import me.tinyoverflow.bookbinder.api.selection.Placement;

/**
 * A part of a box that can be pulled: a corner, the middle of a side, or something in the middle that moves or turns all of it.
 * Each number is -1 for the lower end, 1 for the upper end, and 0 if the box stays as it is in this direction.
 */
record Handle(Kind kind, int x, int y, int z) {
    enum Kind { SIZE, MOVE, TURN }

    /** The eight corners and the six sides. */
    public static final List<Handle> ALL = all();
    /** Moves in every direction. */
    public static final Handle MIDDLE = new Handle(Kind.MOVE, 0, 0, 0);
    public static final Handle RING = new Handle(Kind.TURN, 0, 0, 0);
    /** Each one moves in one direction. */
    public static final List<Handle> ARROWS = ALL.stream().filter(it -> !it.isCorner()).map(it -> new Handle(Kind.MOVE, it.x, it.y, it.z)).toList();

    Handle(int x, int y, int z) { this(Kind.SIZE, x, y, z); }

    private static List<Handle> all() {
        var all = new ArrayList<Handle>();
        for (int x = -1; x <= 1; x++) for (int y = -1; y <= 1; y++) for (int z = -1; z <= 1; z++) {
            int directions = Math.abs(x) + Math.abs(y) + Math.abs(z);
            if (directions == 1 || directions == 3) all.add(new Handle(x, y, z));
        }
        return List.copyOf(all);
    }

    public boolean isCorner() { return x != 0 && y != 0 && z != 0; }
    /** Whether it changes how large the box is. */
    public boolean isSize() { return kind == Kind.SIZE; }
    /** Whether it can be pulled in every direction. */
    public boolean isFree() { return isCorner() || equals(MIDDLE); }

    /** The box after this part of it was moved. At least one block is left. */
    public BlockBox move(BlockBox box, int dx, int dy, int dz) {
        return new BlockBox(
            x < 0 ? Math.min(box.minX() + dx, box.maxX()) : box.minX(), y < 0 ? Math.min(box.minY() + dy, box.maxY()) : box.minY(), z < 0 ? Math.min(box.minZ() + dz, box.maxZ()) : box.minZ(),
            x > 0 ? Math.max(box.maxX() + dx, box.minX()) : box.maxX(), y > 0 ? Math.max(box.maxY() + dy, box.minY()) : box.maxY(), z > 0 ? Math.max(box.maxZ() + dz, box.minZ()) : box.maxZ());
    }

    /** Like above, or everything together. Never larger than the limit. */
    public Placement move(Placement place, int dx, int dy, int dz) {
        if (!isSize()) return place.moved(dx, dy, dz);
        var limit = place.limit();
        var box = move(place.box(), dx, dy, dz);
        return place.withBox(new BlockBox(Math.max(box.minX(), limit.minX()), Math.max(box.minY(), limit.minY()), Math.max(box.minZ(), limit.minZ()),
            Math.min(box.maxX(), limit.maxX()), Math.min(box.maxY(), limit.maxY()), Math.min(box.maxZ(), limit.maxZ())));
    }

    /** One step of the mouse wheel: a side goes outwards, a corner goes up. The middle needs to know where the player is, see {@link Sight#away}. */
    public Placement step(Placement place, int steps) {
        if (kind == Kind.TURN) return place.turned(steps);
        return isFree() ? move(place, 0, steps, 0) : move(place, x * steps, y * steps, z * steps);
    }
}
