package me.tinyoverflow.bookbinder.api.settings;

import java.util.List;
import me.tinyoverflow.bookbinder.api.BookIcon;
import me.tinyoverflow.bookbinder.api.BookPage;
import me.tinyoverflow.bookbinder.api.Pen;
import me.tinyoverflow.bookbinder.api.widget.BookWidget;
import me.tinyoverflow.bookbinder.api.widget.EmptyHint;
import me.tinyoverflow.bookbinder.api.widget.IconButton;
import net.minecraft.network.chat.Component;

/** Replaces a chapter whose mod has failed. All the others still work. */
final class BrokenPages implements Pages {
    private final BookPage left;
    private final BookPage right;

    BrokenPages(ModEntry mod, Runnable back) {
        var button = new IconButton(14, 8, BookIcon.PREVIOUS, Component.translatable("bookbinder.settings.back"), back);
        left = new BookPage() {
            @Override
            public void draw(Pen pen, float delta) {
                pen.heading(mod.name(), 101);
            }

            @Override
            public List<BookWidget> widgets() {
                return List.of(button);
            }
        };
        right = BookPage.right(new EmptyHint(Component.translatable("bookbinder.settings.broken"), Component.translatable("bookbinder.settings.broken.hint", mod.name())));
    }

    @Override public BookPage getLeft() { return left; }
    @Override public BookPage getRight() { return right; }
    @Override public List<Sheet> getSheets() { return List.of(); }
    @Override public Sheet getSelected() { return null; }
    @Override public int getPosition(Sheet sheet) { return 0; }
    @Override public Component getTitle(Sheet sheet) { return null; }
    @Override public BookWidget createContent(Sheet sheet) { throw new IllegalStateException("There is no note"); }
}
