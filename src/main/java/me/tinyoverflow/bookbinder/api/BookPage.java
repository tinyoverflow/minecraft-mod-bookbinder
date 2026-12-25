package me.tinyoverflow.bookbinder.api;

import java.util.List;
import me.tinyoverflow.bookbinder.api.widget.BookWidget;

/** One page of the open book. All positions are in book coordinates. */
public interface BookPage {
    BookPage EMPTY = (pen, delta) -> {};

    void draw(Pen pen, float delta);

    /** Handles a click with the left mouse button. Returns whether it hit something, which plays a sound. */
    default boolean click(double x, double y, boolean doubleClick) {
        return false;
    }

    /** Ready-made parts of the page, drawn after {@link #draw}. Return the same objects every time, they remember their state. */
    default List<BookWidget> widgets() {
        return List.of();
    }

    /** The parts of the page that scroll at the moment. Widgets take care of their own. */
    default List<ScrollArea> scrolls() {
        return List.of();
    }
}
