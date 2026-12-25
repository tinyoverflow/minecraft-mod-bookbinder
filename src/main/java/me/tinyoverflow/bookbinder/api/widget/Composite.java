package me.tinyoverflow.bookbinder.api.widget;

import java.util.List;
import me.tinyoverflow.bookbinder.api.Area;

/** A widget of your own that is made of others. Call {@link #setContent} in the constructor, usually with a {@link Row} or {@link Column}. */
public abstract class Composite extends Container {
    private BookWidget content = new Spacer(0);

    protected Composite() {
        super(new Area(0, 0, 0, 0));
        setWidth(Length.FILL);
    }

    protected final void setContent(BookWidget content) {
        this.content = content;
    }

    @Override
    public int getContentWidth() { return content.wantedWidth(); }

    @Override
    public int getContentHeight(int width) { return content.wantedHeight(width); }

    @Override
    public int getMinWidth() { return content.getMinWidth(); }

    @Override
    public int getMinHeight(int width) { return content.getMinHeight(width); }

    @Override
    public List<BookWidget> getChildren() {
        if (!content.isVisible()) return List.of();
        content.setArea(getArea());
        return List.of(content);
    }
}
