package me.tinyoverflow.bookbinder.internal;

/** Position of slots in a grid. With a scroll bar they move closer together instead of losing a column. */
public record GridLayout(int columns, int columnStep, int rowStep, int left, int rows) {
    public static final int SLOT = 18;
    private static final int STEP = 20;
    /** Scroll bar and the gap next to it. */
    private static final int BAR = 7;

    public static GridLayout of(int count, int width, int height, int wantedColumns) {
        // The frame of the outer slots may stick out by one on each side.
        int fitting = (width + 2 - BAR + 1) / SLOT;
        int columns = Math.clamp(wantedColumns, 1, Math.max(1, fitting));
        int rows = Math.ceilDiv(count, columns);
        int step = step(width + 2, columns);
        if (rows * step - (step - SLOT) <= height) return new GridLayout(columns, step, step, left(width, columns, step), rows);
        int room = width - BAR;
        int tight = step(room + 1, columns);
        return new GridLayout(columns, tight, tight, Math.max(-1, left(room, columns, tight)), rows);
    }

    private static int step(int room, int columns) {
        return columns == 1 ? STEP : Math.clamp((room - SLOT) / (columns - 1), SLOT, STEP);
    }

    private static int left(int width, int columns, int step) {
        return Math.floorDiv(width - ((columns - 1) * step + SLOT), 2);
    }

    public int height() {
        return rows == 0 ? 0 : (rows - 1) * rowStep + SLOT;
    }

    /** The slot at a position relative to the corner of the content, otherwise -1. */
    public int at(double x, double y) {
        int column = (int) Math.floor((x - left) / columnStep);
        int row = (int) Math.floor(y / rowStep);
        boolean between = x - left - column * columnStep >= SLOT || y - row * rowStep >= SLOT;
        return between || column < 0 || column >= columns || row < 0 ? -1 : row * columns + column;
    }
}
