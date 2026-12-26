package me.tinyoverflow.bookbinder.api;

import java.util.List;
import java.util.function.Supplier;
import me.tinyoverflow.bookbinder.api.widget.BookWidget;
import net.minecraft.network.chat.Component;

/** A heading, which can be null, and one widget that fills the rest of the page. */
record ContentPage(Supplier<Component> title, BookWidget content, Area area, int center) implements BookPage {
    ContentPage {
        content.setArea(area);
    }

    @Override
    public void draw(Pen pen, float delta) {
        if (title != null) pen.heading(title.get().getString(), center);
    }

    @Override
    public List<BookWidget> widgets() {
        return List.of(content);
    }
}
