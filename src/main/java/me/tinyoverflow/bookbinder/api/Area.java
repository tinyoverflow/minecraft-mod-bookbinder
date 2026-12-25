package me.tinyoverflow.bookbinder.api;

/** A rectangle in book coordinates. */
public record Area(int x, int y, int w, int h) {
    public double getCenterX() {
        return x + w / 2.0;
    }

    public double getCenterY() {
        return y + h / 2.0;
    }

    public Area at(int x, int y) {
        return new Area(x, y, w, h);
    }

    /** The part that both have in common, empty if there is none. */
    public Area intersect(Area other) {
        int left = Math.max(x, other.x);
        int top = Math.max(y, other.y);
        return new Area(left, top, Math.max(0, Math.min(x + w, other.x + other.w) - left), Math.max(0, Math.min(y + h, other.y + other.h) - top));
    }

    public boolean contains(double px, double py) {
        return px >= x && px < x + w && py >= y && py < y + h;
    }
}
