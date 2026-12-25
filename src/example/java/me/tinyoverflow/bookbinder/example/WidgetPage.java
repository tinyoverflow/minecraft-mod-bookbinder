package me.tinyoverflow.bookbinder.example;

import java.util.List;
import me.tinyoverflow.bookbinder.api.BookPage;
import me.tinyoverflow.bookbinder.api.Pen;
import me.tinyoverflow.bookbinder.api.widget.BookWidget;

/** A page with a heading in the middle and widgets below it. */
record WidgetPage(String title, int center, List<BookWidget> widgets) implements BookPage {
    @Override
    public void draw(Pen pen, float delta) {
        pen.heading(title, center);
    }
}
