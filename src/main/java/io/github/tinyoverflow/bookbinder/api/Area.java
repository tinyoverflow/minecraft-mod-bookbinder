package io.github.tinyoverflow.bookbinder.api;

/** A rectangle in book coordinates. */
public record Area(int x, int y, int w, int h) {
    public double getCenterX() {
        return x + w / 2.0;
    }

    public double getCenterY() {
        return y + h / 2.0;
    }

    public boolean contains(double px, double py) {
        return px >= x && px < x + w && py >= y && py < y + h;
    }
}
