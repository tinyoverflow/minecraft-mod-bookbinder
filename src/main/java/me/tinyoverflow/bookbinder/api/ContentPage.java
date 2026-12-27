package me.tinyoverflow.bookbinder.api;

import java.util.List;
import java.util.function.Supplier;
import me.tinyoverflow.bookbinder.internal.BookLayout;
import me.tinyoverflow.bookbinder.api.widget.BookWidget;
import net.minecraft.network.chat.Component;

/** A heading, which can be null, and one widget that fills the rest of the page. */
record ContentPage(Supplier<Component> title, BookWidget content, int x) implements BookPage {
    private static final int WIDTH = 176;
    /** Space below everything. */
    private static final int BOTTOM = 16;

    ContentPage {
        place(title, content, x);
    }

    /** The book can become higher or lower at any time. */
    private static void place(Supplier<Component> title, BookWidget content, int x) {
        int y = title == null ? 10 : 32;
        var area = new Area(x, y, WIDTH, BookLayout.height() - BOTTOM - y);
        if (!area.equals(content.getArea())) content.setArea(area);
    }

    @Override
    public void draw(Pen pen, float delta) {
        if (title != null) pen.heading(title.get().getString(), x + WIDTH / 2 - (x < BookLayout.WIDTH / 2 ? 1 : 0));
    }

    @Override
    public List<BookWidget> widgets() {
        place(title, content, x);
        return List.of(content);
    }
}
