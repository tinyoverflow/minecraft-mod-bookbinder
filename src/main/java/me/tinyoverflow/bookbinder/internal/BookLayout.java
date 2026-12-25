package me.tinyoverflow.bookbinder.internal;

import me.tinyoverflow.bookbinder.api.Area;

/** Size and position of the book and its tabs. The origin is the top left corner of the cover. */
public final class BookLayout {
    public static final int WIDTH = 396;
    public static final int HEIGHT = 220;
    public static final int TABS_WIDTH = 26;
    /** Inactive tabs are pushed this far into the book. */
    public static final int TAB_INSET = 3;
    public static final int MAX_TABS = 6;
    private static final int EDGE = 8;
    private static final int TAB_ICON = 16;
    private static final int SCREEN_MARGIN = 16;

    private BookLayout() {}

    /** Shrinks the book if it does not fit on the screen, but never enlarges it. */
    public static float scale(int guiWidth, int guiHeight) {
        return Math.min(1f, Math.min(
            (float) (guiWidth - SCREEN_MARGIN) / (WIDTH + TABS_WIDTH),
            (float) (guiHeight - SCREEN_MARGIN) / HEIGHT));
    }

    /** On half pixels, tiled textures show a line at every tile border. */
    public static float wholePixel(float value, int guiScale) {
        return (float) Math.round(value * guiScale) / guiScale;
    }

    /** Moves something that opens above the pages away from the edge of the cover. */
    public static Area keepInside(Area area) {
        return area.at(
            Math.max(EDGE, Math.min(area.x(), WIDTH - EDGE - area.w())),
            Math.max(EDGE, Math.min(area.y(), HEIGHT - EDGE - area.h())));
    }

    public static Area tab(int index) {
        return new Area(-25, 16 + index * 30, 25, 26);
    }

    /** Centered in the visible part of the tab. */
    public static Area tabIcon(int index, boolean active) {
        Area tab = tab(index);
        int hidden = active ? 0 : TAB_INSET;
        return new Area(tab.x() + hidden + (tab.w() - hidden - TAB_ICON) / 2, tab.y() + 5, TAB_ICON, TAB_ICON);
    }
}
