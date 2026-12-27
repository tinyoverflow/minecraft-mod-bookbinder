package me.tinyoverflow.bookbinder.internal;

import me.tinyoverflow.bookbinder.api.TabSide;

/**
 * Where the book is in the window.
 *
 * @param scale size of the book, compared to the size of the GUI
 * @param x left edge of the cover in the window
 * @param height of the book in its own coordinates
 * @param noteWidth how much of the note is visible next to the book. 0 if there is no space, then only a corner of it looks out
 * @param noteLeft whether the note is at the left of the book, because the tabs are at the right
 */
public record BookPlace(float scale, float x, float y, int height, int noteWidth, boolean noteLeft) {
    private static final int MARGIN = 16;
    private static final int MIN_NOTE = 120;
    private static final int MAX_NOTE = 140;
    /** The visible part of the corner. */
    public static final int CORNER = 14;
    /** Below it, texts are too small to read. */
    private static final int SMALLEST = 2;

    /** @param note whether the book has one, no matter if it is visible
     *  @param tabs null without tabs
     *  @param highest how high the book may become if there is space */
    public static BookPlace of(int width, int height, int guiScale, boolean note, TabSide tabs, int highest) {
        int besides = tabs == TabSide.LEFT || tabs == TabSide.RIGHT ? BookLayout.TABS_WIDTH : 0;
        int above = tabs == TabSide.TOP || tabs == TabSide.BOTTOM ? BookLayout.TABS_WIDTH : 0;
        int bookWidth = BookLayout.WIDTH + besides;
        int bookHeight = BookLayout.MIN_HEIGHT + above;
        float scale = 0;
        int noteWidth = 0;
        if (note) for (int step = guiScale; scale == 0 && step >= Math.min(SMALLEST, guiScale); step--) {
            // Whole steps of the GUI scale, so all pixels stay equally large.
            float next = (float) step / guiScale;
            int room = (int) ((width - MARGIN) / next) - bookWidth;
            if (room < MIN_NOTE || (height - MARGIN) / next < bookHeight) continue;
            scale = next;
            noteWidth = Math.min(MAX_NOTE, room);
        }
        int beside = noteWidth > 0 ? noteWidth : note ? CORNER : 0;
        if (scale == 0) scale = Math.min(1f, Math.min((float) (width - MARGIN) / (bookWidth + beside), (float) (height - MARGIN) / bookHeight));
        int bookGrown = Math.clamp((int) ((height - MARGIN) / scale) - above, BookLayout.MIN_HEIGHT, highest);
        boolean left = tabs == TabSide.RIGHT;
        float x = (width - (bookWidth + beside) * scale) / 2 + ((tabs == TabSide.LEFT ? besides : 0) + (left ? beside : 0)) * scale;
        float y = (height - (bookGrown + above) * scale) / 2 + (tabs == TabSide.TOP ? above : 0) * scale;
        return new BookPlace(scale, BookLayout.wholePixel(x, guiScale), BookLayout.wholePixel(y, guiScale), bookGrown, noteWidth, left);
    }
}
