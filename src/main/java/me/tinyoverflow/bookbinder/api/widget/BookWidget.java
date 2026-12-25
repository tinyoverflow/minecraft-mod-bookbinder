package me.tinyoverflow.bookbinder.api.widget;

import java.util.List;
import me.tinyoverflow.bookbinder.api.Area;
import me.tinyoverflow.bookbinder.api.BookField;
import me.tinyoverflow.bookbinder.api.BookPage;
import me.tinyoverflow.bookbinder.api.Pen;
import me.tinyoverflow.bookbinder.api.ScrollArea;
import net.minecraft.client.input.KeyEvent;

/** A part of a page that draws itself and reacts to the player. Pages list them in {@link BookPage#widgets}. */
public abstract class BookWidget {
    private Area area;

    protected BookWidget(Area area) {
        this.area = area;
    }

    public final Area getArea() {
        return area;
    }

    /** Lists move their entries with it. */
    public void setArea(Area area) {
        this.area = area;
    }

    public abstract void draw(Pen pen, float delta);

    /** Called for clicks inside of the area. True plays a sound and makes {@link #drag} follow. */
    public boolean click(double x, double y, boolean doubleClick) {
        return false;
    }

    /** The mouse moved while it was held down, possibly outside of the area. */
    public void drag(double x, double y) {}

    public void release() {}

    /** A key was pressed while nothing is open above the page. True if the book should ignore it. */
    public boolean key(KeyEvent event) {
        return false;
    }

    /** Null without a part that scrolls. */
    public ScrollArea getScroll() {
        return null;
    }

    /** Null without a text field. */
    public BookField getField() {
        return null;
    }

    /** What this widget can open, null if there is nothing. */
    public BookOverlay getOverlay() {
        return null;
    }

    /** Widgets inside of this one. It draws them itself and passes clicks on. */
    public List<? extends BookWidget> getChildren() {
        return List.of();
    }
}
