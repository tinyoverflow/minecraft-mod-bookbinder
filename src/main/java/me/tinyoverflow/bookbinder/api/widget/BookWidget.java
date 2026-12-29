package me.tinyoverflow.bookbinder.api.widget;

import java.util.List;
import java.util.function.BooleanSupplier;
import me.tinyoverflow.bookbinder.api.Area;
import me.tinyoverflow.bookbinder.api.BookField;
import me.tinyoverflow.bookbinder.api.BookPage;
import me.tinyoverflow.bookbinder.api.Pen;
import me.tinyoverflow.bookbinder.api.ScrollArea;
import net.minecraft.client.input.KeyEvent;

/** A part of a page that draws itself and reacts to the player. Pages list them in {@link BookPage#widgets}. */
public abstract class BookWidget {
    private Area area;
    /** The size it was created with. */
    private final int ownWidth;
    private final int ownHeight;
    private Length width = Length.CONTENT;
    private Length height = Length.CONTENT;
    private BooleanSupplier visible = () -> true;

    protected BookWidget(Area area) {
        this.area = area;
        ownWidth = area.w();
        ownHeight = area.h();
    }

    public final Area getArea() {
        return area;
    }

    /** Lists move their entries with it. */
    public void setArea(Area area) {
        this.area = area;
    }

    /** Width it needs for its content, usually the one it was created with. */
    public int getContentWidth() { return ownWidth; }

    /** Height it needs for its content if it is that wide. */
    public int getContentHeight(int width) { return ownHeight; }

    /** A {@link Row} does not make it narrower. */
    public int getMinWidth() { return width.kind == Length.Kind.CONTENT ? getContentWidth() : 0; }

    /** A {@link Column} does not make it lower. */
    public int getMinHeight(int width) { return getContentHeight(width); }

    public final Length getWidth() { return width; }
    public final Length getHeight() { return height; }

    /** Only matters in a {@link Row} or {@link Column}. */
    public final BookWidget setWidth(Length width) {
        this.width = width;
        return this;
    }

    /** Only matters in a {@link Row} or {@link Column}. */
    public final BookWidget setHeight(Length height) {
        this.height = height;
        return this;
    }

    final int wantedWidth() { return width.wanted(getContentWidth()); }
    final int wantedHeight(int width) { return height.wanted(getContentHeight(width)); }

    /** Asked all the time. An invisible widget takes no space and gets no input. */
    public final BookWidget setVisible(BooleanSupplier visible) {
        this.visible = visible;
        return this;
    }

    public final boolean isVisible() {
        return visible.getAsBoolean();
    }

    public abstract void draw(Pen pen, float delta);

    /** Called for clicks inside of the area. True plays a sound and makes {@link #drag} follow. */
    public boolean click(double x, double y, boolean doubleClick) {
        return false;
    }

    /** The right mouse button was pressed inside of the area. True if it used that, usually to open a {@link ContextMenu}. The innermost widget is asked first. */
    public boolean rightClick(double x, double y) {
        return false;
    }

    /** The mouse moved while it was held down, possibly outside of the area. */
    public void drag(double x, double y) {}

    public void release() {}

    /**
     * The mouse wheel turned above it, upwards if the amount is positive. True if it used that, otherwise the page scrolls.
     * Everything in a {@link #getScroll} works without this.
     */
    public boolean scroll(double x, double y, double amount) {
        return false;
    }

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
