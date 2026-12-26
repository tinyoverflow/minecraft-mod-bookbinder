package me.tinyoverflow.bookbinder.api;

/** The edge of the book its tabs are at. The player chooses it for all books. */
public enum TabSide {
    LEFT, RIGHT, TOP, BOTTOM;

    /** Whether the tabs are next to each other. */
    public boolean isHorizontal() {
        return this == TOP || this == BOTTOM;
    }
}
