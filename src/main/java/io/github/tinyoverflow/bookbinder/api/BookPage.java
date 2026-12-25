package io.github.tinyoverflow.bookbinder.api;

import java.util.List;

/** One page of the open book. All positions are in book coordinates. */
public interface BookPage {
    BookPage EMPTY = (pen, delta) -> {};

    void draw(Pen pen, float delta);

    /** Handles a click with the left mouse button. Returns whether it hit something, which plays a sound. */
    default boolean click(double x, double y, boolean doubleClick) {
        return false;
    }

    /** The parts of the page that scroll at the moment. */
    default List<ScrollArea> scrolls() {
        return List.of();
    }
}
