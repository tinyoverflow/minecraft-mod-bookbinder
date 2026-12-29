package me.tinyoverflow.bookbinder.api.widget;

import java.util.List;
import java.util.function.Supplier;
import me.tinyoverflow.bookbinder.api.Area;
import me.tinyoverflow.bookbinder.api.Pen;
import me.tinyoverflow.bookbinder.internal.BookLayout;

/**
 * A note with a widget of your choice, usually a {@link Column}. It is as large as its content and stays inside of the book.
 * Give it to a {@link TextButton}, {@link IconButton} or {@link InputButton}, or return it from {@link BookWidget#getOverlay}.
 */
public final class Popover extends BookOverlay {
    private static final int DISTANCE = 2;
    private static final int MARGIN = 8;

    private final BookWidget content;
    private Supplier<Area> anchor = () -> new Area(BookLayout.WIDTH / 2, BookLayout.height() / 2, 0, 0);
    private Runnable prepare = () -> {};
    private Align align = Align.START;
    private int padding = 8;
    private int look = 1;
    private boolean centered;
    private int contentWidth;
    /** Null to follow the content. */
    private Supplier<Area> place;
    private boolean held;

    public Popover(BookWidget content) {
        this.content = content;
    }

    /** It opens below this widget. Buttons do that themselves. */
    public Popover attachTo(BookWidget widget) {
        anchor = widget::getArea;
        return this;
    }

    /** Which edge it has in common with its widget, the left one if you do not change it. */
    public Popover setAlign(Align align) {
        this.align = align;
        return this;
    }

    /** Distance between the edge of the note and its content, 8 if you do not change it. */
    public Popover setPadding(int padding) {
        this.padding = padding;
        return this;
    }

    /** Always covers this area, whatever its content needs. It can be larger than the book, see {@link me.tinyoverflow.bookbinder.api.BookbinderScreen#getVisibleArea}. */
    public Popover setPlace(Supplier<Area> place) {
        this.place = place;
        return this;
    }

    /** In the middle of the book with everything else darker, for questions the player has to answer. */
    public Popover setCentered() {
        centered = true;
        return this;
    }

    /** Runs whenever it opens, before it is measured. */
    public Popover setPrepare(Runnable prepare) {
        this.prepare = prepare;
        return this;
    }

    /** How the paper is crumpled. */
    Popover setLook(int look) {
        this.look = look;
        return this;
    }

    public BookWidget getContent() {
        return content;
    }

    @Override
    protected void opened() {
        held = false;
        prepare.run();
        hideInside(content);
        contentWidth = Math.min(content.wantedWidth(), BookLayout.WIDTH - 2 * (MARGIN + padding));
        place();
    }

    /** Something inside may still have been open when this was closed. */
    private static void hideInside(BookWidget widget) {
        if (widget.getOverlay() != null) widget.getOverlay().hide();
        widget.getChildren().forEach(Popover::hideInside);
    }

    /** The content can become higher or lower at any time, the width stays. */
    private void place() {
        if (place != null) {
            Area area = BookLayout.keepOnScreen(place.get(), 0);
            contentWidth = area.w() - 2 * padding;
            setArea(area);
            content.setArea(new Area(area.x() + padding, area.y() + padding, contentWidth, area.h() - 2 * padding));
            return;
        }
        int width = contentWidth + 2 * padding;
        int height = Math.min(content.wantedHeight(contentWidth) + 2 * padding, BookLayout.height() - 2 * MARGIN);
        Area from = anchor.get();
        Area area = centered ? new Area((BookLayout.WIDTH - width) / 2, (BookLayout.height() - height) / 2, width, height)
            : BookLayout.keepInside(new Area(from.x() + align.offset(from.w(), width), from.y() + from.h() + DISTANCE, width, height));
        setArea(area);
        content.setArea(new Area(area.x() + padding, area.y() + padding, contentWidth, height - 2 * padding));
    }

    @Override
    protected Area getSource() { return centered || place != null ? getArea() : anchor.get(); }

    @Override
    public boolean dims() {
        return centered;
    }

    @Override
    public void draw(Pen pen, float delta) {
        place();
        Area area = getArea();
        int height = (int) Math.round(area.h() * getUnfolded());
        if (height < 2) return;
        // In the middle of the book it unfolds in both directions.
        int y = centered ? area.y() + (area.h() - height) / 2 : area.y();
        // The shadow of the note is outside of it.
        pen.getSkin().note(pen.getGraphics(), area.x(), y, area.w(), height, look);
        pen.clip(new Area(area.x(), y, area.w(), height), () -> {
            if (content.isVisible()) content.draw(pen, delta);
        });
    }

    @Override
    public boolean click(double x, double y, boolean doubleClick) {
        held = content.isVisible() && content.getArea().contains(x, y) && content.click(x, y, doubleClick);
        return held;
    }

    @Override
    public void drag(double x, double y) {
        if (held) content.drag(x, y);
    }

    @Override
    public void release() {
        if (held) content.release();
        held = false;
    }

    @Override
    public List<BookWidget> getChildren() {
        return List.of(content);
    }
}
