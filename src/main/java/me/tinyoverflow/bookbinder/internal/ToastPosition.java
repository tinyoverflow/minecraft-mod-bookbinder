package me.tinyoverflow.bookbinder.internal;

/** Where toasts appear. In the corners they slide sideways, in the middle vertically. */
public enum ToastPosition {
    TOP_LEFT, TOP, TOP_RIGHT, BOTTOM_LEFT, BOTTOM, BOTTOM_RIGHT;

    static final int WIDTH = 160;
    static final int MARGIN = 5;
    /** Reaches beyond the edge, so the shadow is hidden too. */
    private static final int BEYOND = 4;

    public boolean isTop() {
        return ordinal() < BOTTOM_LEFT.ordinal();
    }

    public boolean isMiddle() {
        return this == TOP || this == BOTTOM;
    }

    /** {@code shown} goes from 0, outside of the window, to 1, arrived. */
    double x(double shown, int screenWidth) {
        if (isMiddle()) return (screenWidth - WIDTH) / 2.0;
        double hidden = (1 - shown) * (WIDTH + MARGIN + BEYOND);
        boolean left = this == TOP_LEFT || this == BOTTOM_LEFT;
        return left ? MARGIN - hidden : screenWidth - MARGIN - WIDTH + hidden;
    }

    /** {@code offset} is the distance to the edge, {@code base} that of the first toast. */
    double y(double shown, double offset, double height, int screenHeight, int base) {
        double y = isTop() ? offset : screenHeight - offset - height;
        if (!isMiddle()) return y;
        double hidden = 1 - shown;
        return isTop() ? y - hidden * (offset + height + BEYOND) : y + hidden * (offset - base + height + BEYOND);
    }
}
