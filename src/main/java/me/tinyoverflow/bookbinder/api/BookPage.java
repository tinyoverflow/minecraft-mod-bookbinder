package me.tinyoverflow.bookbinder.api;

import java.util.List;
import java.util.function.Supplier;
import me.tinyoverflow.bookbinder.api.widget.BookWidget;
import net.minecraft.network.chat.Component;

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

    /** What looks out from behind the book while this page is open, null for nothing. The note of the left page is preferred. */
    default BookNote<?> getNote() {
        return null;
    }

    /** The same page with a note next to the book. */
    default BookPage withNote(BookNote<?> note) {
        return new NotedPage(this, note);
    }

    /** A page on the left with a heading and everything else in one widget, usually a {@link me.tinyoverflow.bookbinder.api.widget.Column}. */
    static BookPage left(Component title, BookWidget content) {
        return left(() -> title, content);
    }

    /** The same on the right. */
    static BookPage right(Component title, BookWidget content) {
        return right(() -> title, content);
    }

    /** With a heading that can change. */
    static BookPage left(Supplier<Component> title, BookWidget content) {
        return new ContentPage(title, content, new Area(14, 32, 176, 172), 101);
    }

    /** The same on the right. */
    static BookPage right(Supplier<Component> title, BookWidget content) {
        return new ContentPage(title, content, new Area(206, 32, 176, 172), 294);
    }

    /** Without a heading, so the widget fills the whole page. */
    static BookPage left(BookWidget content) {
        return new ContentPage(null, content, new Area(14, 10, 176, 194), 101);
    }

    /** The same on the right. */
    static BookPage right(BookWidget content) {
        return new ContentPage(null, content, new Area(206, 10, 176, 194), 294);
    }
}
