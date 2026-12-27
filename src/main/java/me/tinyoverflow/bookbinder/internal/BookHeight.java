package me.tinyoverflow.bookbinder.internal;

/** How high books are. */
public enum BookHeight {
    /** As high as the window allows. */
    AUTOMATIC(BookLayout.MAX_HEIGHT),
    COMPACT(BookLayout.MIN_HEIGHT);

    private final int highest;

    BookHeight(int highest) {
        this.highest = highest;
    }

    public int getHighest() {
        return highest;
    }
}
