package me.tinyoverflow.bookbinder.api.widget;

/** Allowed numbers. Both ends are always allowed, even if the steps do not hit the upper one. */
public record NumberRange(int min, int max, int step) {
    public NumberRange {
        if (step < 1 || min > max) throw new IllegalArgumentException("Impossible range: " + min + " to " + max + ", step " + step);
    }

    /** The closest allowed number. */
    public int limit(long value) {
        if (value <= min) return min;
        if (value >= max) return max;
        return (int) Math.min(max, min + Math.round((double) (value - min) / step) * step);
    }

    /** The number at a position from 0 to 1. */
    public int at(double share) {
        return limit(Math.round(min + Math.clamp(share, 0, 1) * ((double) max - min)));
    }

    /** The position of a number from 0 to 1. */
    public double share(int value) {
        return min == max ? 0 : Math.clamp(((double) value - min) / ((double) max - min), 0, 1);
    }
}
