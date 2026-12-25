package me.tinyoverflow.bookbinder.example;

/** What {@code settings.xml} changes. */
public final class SettingsModel {
    public enum Mode { NEXT, BEST, ALL }

    public boolean throughWalls = true;
    public Mode mode = Mode.BEST;
    public int color = 0xd9883d;
    private int distance = 64;

    public int getDistance() {
        return distance;
    }

    /** A setter is the place for everything that has to happen after a change. */
    public void setDistance(int distance) {
        this.distance = distance;
    }
}
