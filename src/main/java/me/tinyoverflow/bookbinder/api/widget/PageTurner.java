package me.tinyoverflow.bookbinder.api.widget;

import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import me.tinyoverflow.bookbinder.api.Area;
import me.tinyoverflow.bookbinder.api.BookIcon;
import me.tinyoverflow.bookbinder.api.Pen;
import net.minecraft.network.chat.Component;

/** Arrows to turn pages, with the number between them. */
public final class PageTurner extends BookWidget {
    private final IntSupplier pages;
    private final IntConsumer change;
    private int page;

    public PageTurner(IntSupplier pages, IntConsumer change) {
        this(0, 0, 176, pages, change);
        setWidth(Length.FILL);
    }

    /** @param change called with the new page, the first one is 0 */
    public PageTurner(int x, int y, int width, IntSupplier pages, IntConsumer change) {
        super(new Area(x, y, width, IconButton.SIZE));
        this.pages = pages;
        this.change = change;
    }

    private int last() {
        return Math.max(0, pages.getAsInt() - 1);
    }

    /** From 0. Never beyond the last page, even if there are fewer than before. */
    public int getPage() {
        return Math.min(page, last());
    }

    public void setPage(int page) {
        this.page = Math.clamp(page, 0, last());
    }

    private Area previous() { return new Area(getArea().x(), getArea().y(), IconButton.SIZE, IconButton.SIZE); }
    private Area next() { return new Area(getArea().x() + getArea().w() - IconButton.SIZE, getArea().y(), IconButton.SIZE, IconButton.SIZE); }

    @Override
    public int getMinWidth() { return 80; }

    @Override
    public void draw(Pen pen, float delta) {
        var colors = pen.getSkin().getPage();
        pen.button(previous(), BookIcon.PREVIOUS, getPage() > 0);
        pen.button(next(), BookIcon.NEXT, getPage() < last());
        pen.textCenter(Component.translatable("bookbinder.page", getPage() + 1, last() + 1).getString(), getArea().x() + getArea().w() / 2, getArea().y() + 5, colors.text(), colors.shadow());
    }

    @Override
    public boolean click(double x, double y, boolean doubleClick) {
        int now = getPage();
        int wanted = previous().contains(x, y) ? now - 1 : next().contains(x, y) ? now + 1 : now;
        if (wanted == now || wanted < 0 || wanted > last()) return false;
        page = wanted;
        change.accept(page);
        return true;
    }
}
