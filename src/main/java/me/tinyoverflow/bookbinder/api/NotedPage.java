package me.tinyoverflow.bookbinder.api;

import java.util.List;
import me.tinyoverflow.bookbinder.api.widget.BookWidget;

/** Any page together with a note. */
record NotedPage(BookPage page, BookNote<?> note) implements BookPage {
    @Override public void draw(Pen pen, float delta) { page.draw(pen, delta); }
    @Override public boolean click(double x, double y, boolean doubleClick) { return page.click(x, y, doubleClick); }
    @Override public List<BookWidget> widgets() { return page.widgets(); }
    @Override public List<ScrollArea> scrolls() { return page.scrolls(); }
    @Override public BookNote<?> getNote() { return note; }
}
