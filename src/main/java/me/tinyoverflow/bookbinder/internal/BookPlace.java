package me.tinyoverflow.bookbinder.internal;

/**
 * Where the book is in the window.
 *
 * @param scale size of the book, compared to the size of the GUI
 * @param x left edge of the cover in the window
 * @param noteWidth how much of the note is visible next to the book. 0 if there is no space, then only a corner of it looks out
 */
public record BookPlace(float scale, float x, float y, int noteWidth) {
    private static final int MARGIN = 16;
    private static final int MIN_NOTE = 120;
    private static final int MAX_NOTE = 140;
    /** The visible part of the corner. */
    public static final int CORNER = 14;
    /** Below it, texts are too small to read. */
    private static final int SMALLEST = 2;

    /** @param note whether the book has one, no matter if it is visible */
    public static BookPlace of(int width, int height, int guiScale, boolean note) {
        int book = BookLayout.WIDTH + BookLayout.TABS_WIDTH;
        if (note) for (int step = guiScale; step >= Math.min(SMALLEST, guiScale); step--) {
            // Whole steps of the GUI scale, so all pixels stay equally large.
            float scale = (float) step / guiScale;
            int room = (int) ((width - MARGIN) / scale) - book;
            if (room < MIN_NOTE || (height - MARGIN) / scale < BookLayout.HEIGHT) continue;
            return at(width, height, guiScale, scale, Math.min(MAX_NOTE, room), Math.min(MAX_NOTE, room));
        }
        int corner = note ? CORNER : 0;
        float scale = Math.min(1f, Math.min((float) (width - MARGIN) / (book + corner), (float) (height - MARGIN) / BookLayout.HEIGHT));
        return at(width, height, guiScale, scale, corner, 0);
    }

    private static BookPlace at(int width, int height, int guiScale, float scale, int beside, int noteWidth) {
        float x = (width - (BookLayout.WIDTH + BookLayout.TABS_WIDTH + beside) * scale) / 2 + BookLayout.TABS_WIDTH * scale;
        return new BookPlace(scale, BookLayout.wholePixel(x, guiScale), BookLayout.wholePixel((height - BookLayout.HEIGHT * scale) / 2, guiScale), noteWidth);
    }
}
