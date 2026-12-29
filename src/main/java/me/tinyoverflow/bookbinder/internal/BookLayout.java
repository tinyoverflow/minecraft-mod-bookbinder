package me.tinyoverflow.bookbinder.internal;

import me.tinyoverflow.bookbinder.api.Area;
import me.tinyoverflow.bookbinder.api.TabSide;
import org.joml.Matrix3x2fc;
import org.joml.Vector2f;

/** Size and position of the book and its tabs. The origin is the top left corner of the cover. */
public final class BookLayout {
    public static final int WIDTH = 396;
    /** The smallest and the largest height, the book is as high as the window allows. */
    public static final int MIN_HEIGHT = 220;
    public static final int MAX_HEIGHT = 320;
    /** How far tabs stick out. */
    public static final int TABS_WIDTH = 26;
    /** Inactive tabs are pushed this far into the book. */
    private static final int TAB_INSET = 3;
    private static final int EDGE = 8;
    private static final int TAB_ICON = 16;
    private static final int FIRST_TAB = 16;
    private static final int TAB_STEP = 30;
    private static final int TAB_LENGTH = 26;
    private static final int TAB_DEPTH = 25;
    private static final int ARROW = 11;
    /** Less than that is not a part of a pixel, but a number that is not exact. */
    private static final float ROUNDING = .01F;
    /** Of the open book, only one can be on the screen. */
    private static int height = MIN_HEIGHT;
    /** Everything that can be seen, larger than the book. */
    private static Area screen = new Area(0, 0, WIDTH, MIN_HEIGHT);

    private BookLayout() {}

    /** Height of the open book. */
    public static int height() {
        return height;
    }

    public static void setHeight(int height) {
        BookLayout.height = Math.clamp(height, MIN_HEIGHT, MAX_HEIGHT);
    }

    /** What is visible around the open book too, in its coordinates. */
    public static Area screen() {
        return screen;
    }

    public static void setScreen(Area screen) {
        BookLayout.screen = screen;
    }

    /** For something that may be larger than the book. */
    public static Area keepOnScreen(Area area, int margin) {
        return area.at(
            Math.max(screen.x() + margin, Math.min(area.x(), screen.x() + screen.w() - margin - area.w())),
            Math.max(screen.y() + margin, Math.min(area.y(), screen.y() + screen.h() - margin - area.h())));
    }

    /** On half pixels, tiled textures show a line at every tile border. */
    public static float wholePixel(float value, int guiScale) {
        return (float) Math.round(value * guiScale) / guiScale;
    }

    /** The pixels of the interface that an area covers, even if only partly. */
    public static Area wholePixels(Matrix3x2fc pose, Area area) {
        var from = pose.transformPosition(area.x(), area.y(), new Vector2f());
        var to = pose.transformPosition(area.x() + area.w(), area.y() + area.h(), new Vector2f());
        int x = (int) Math.floor(from.x + ROUNDING);
        int y = (int) Math.floor(from.y + ROUNDING);
        return new Area(x, y, Math.max(0, (int) Math.ceil(to.x - ROUNDING) - x), Math.max(0, (int) Math.ceil(to.y - ROUNDING) - y));
    }

    /** Moves something that opens above the pages away from the edge of the cover. */
    public static Area keepInside(Area area) {
        return area.at(
            Math.max(EDGE, Math.min(area.x(), WIDTH - EDGE - area.w())),
            Math.max(EDGE, Math.min(area.y(), height - EDGE - area.h())));
    }

    /** How many tabs fit at this edge. */
    public static int tabs(TabSide side) {
        return ((side.isHorizontal() ? WIDTH : height) - FIRST_TAB - 12) / TAB_STEP;
    }

    /** Something at the edge: {@code from} and {@code length} go along it, {@code in} is the distance to the book. */
    private static Area atEdge(TabSide side, int from, int length, int in, int depth) {
        return switch (side) {
            case LEFT -> new Area(-in - depth, from, depth, length);
            case RIGHT -> new Area(WIDTH + in, from, depth, length);
            case TOP -> new Area(from, -in - depth, length, depth);
            case BOTTOM -> new Area(from, height + in, length, depth);
        };
    }

    /** Where a tab can be clicked. */
    public static Area tab(TabSide side, int index) {
        return atEdge(side, FIRST_TAB + index * TAB_STEP, TAB_LENGTH, 0, TAB_DEPTH);
    }

    /** The tab for the settings is set apart at the end. */
    public static Area lastTab(TabSide side) {
        return atEdge(side, (side.isHorizontal() ? WIDTH : height) - FIRST_TAB - TAB_LENGTH, TAB_LENGTH, 0, TAB_DEPTH);
    }

    /** Button in front of the first tab. */
    public static Area previousTabs(TabSide side) {
        return atEdge(side, 2, ARROW, 4, 15);
    }

    /** Button after that many tabs. */
    public static Area nextTabs(TabSide side, int tabs) {
        return atEdge(side, FIRST_TAB + (tabs - 1) * TAB_STEP + TAB_LENGTH + 1, ARROW, 4, 15);
    }

    /** Where the tab is drawn. Its end is below the book. */
    public static Area drawnTab(TabSide side, Area tab, boolean active) {
        int in = active ? 0 : TAB_INSET;
        return switch (side) {
            case LEFT -> tab.at(tab.x() + in, tab.y());
            case RIGHT -> tab.at(tab.x() - in, tab.y());
            case TOP -> tab.at(tab.x(), tab.y() + in);
            case BOTTOM -> tab.at(tab.x(), tab.y() - in);
        };
    }

    /** Centered in the visible part of the tab. */
    public static Area tabIcon(TabSide side, Area tab, boolean active) {
        int visible = TAB_DEPTH - (active ? 0 : TAB_INSET);
        int across = (visible - TAB_ICON) / 2;
        int hidden = TAB_DEPTH - visible;
        int along = (TAB_LENGTH - TAB_ICON) / 2;
        return switch (side) {
            case LEFT -> new Area(tab.x() + hidden + across, tab.y() + along, TAB_ICON, TAB_ICON);
            case RIGHT -> new Area(tab.x() + visible - across - TAB_ICON, tab.y() + along, TAB_ICON, TAB_ICON);
            case TOP -> new Area(tab.x() + along, tab.y() + hidden + across, TAB_ICON, TAB_ICON);
            case BOTTOM -> new Area(tab.x() + along, tab.y() + visible - across - TAB_ICON, TAB_ICON, TAB_ICON);
        };
    }
}
