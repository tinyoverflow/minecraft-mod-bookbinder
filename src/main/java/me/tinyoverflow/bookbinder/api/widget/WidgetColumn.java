package me.tinyoverflow.bookbinder.api.widget;

import java.util.ArrayList;
import java.util.List;
import me.tinyoverflow.bookbinder.api.Area;
import me.tinyoverflow.bookbinder.api.Pen;
import me.tinyoverflow.bookbinder.api.ScrollArea;

/** Widgets below each other. If there are too many, they make room for a scroll bar. */
public final class WidgetColumn extends BookWidget {
    private record Child(BookWidget widget, int top, int width) {}

    private final ScrollArea scroll;
    private final int gap;
    private final List<Child> children = new ArrayList<>();
    private int height;
    private BookWidget held;

    /** @param view the visible part, the scroll bar is at its right edge
     *  @param gap distance between two widgets */
    public WidgetColumn(Area view, int gap) {
        super(view);
        this.gap = gap;
        scroll = new ScrollArea(view, view.x() + view.w() - 5);
    }

    /** The position of the widget does not matter, its size does. */
    public WidgetColumn add(BookWidget widget) {
        int top = children.isEmpty() ? 0 : height + gap;
        children.add(new Child(widget, top, widget.getArea().w()));
        height = top + widget.getArea().h();
        scroll.setContent(height);
        arrange();
        return this;
    }

    public void clear() {
        children.clear();
        height = 0;
        scroll.setContent(0);
    }

    private void arrange() {
        Area view = scroll.getView();
        int room = view.w() - (scroll.canScroll() ? 9 : 0);
        for (Child child : children) {
            child.widget.setArea(new Area(view.x(), view.y() + child.top - scroll.getOffset(), Math.min(child.width, room), child.widget.getArea().h()));
        }
    }

    @Override
    public List<BookWidget> getChildren() {
        arrange();
        return children.stream().map(Child::widget).toList();
    }

    @Override
    public void draw(Pen pen, float delta) {
        Area view = scroll.getView();
        scroll.draw(pen, () -> {
            for (BookWidget child : getChildren()) {
                Area area = child.getArea();
                if (area.y() < view.y() + view.h() + 1 && area.y() + area.h() >= view.y()) child.draw(pen, delta);
            }
        });
    }

    @Override
    public boolean click(double x, double y, boolean doubleClick) {
        held = null;
        for (BookWidget child : getChildren()) {
            if (!child.getArea().contains(x, y) || !child.click(x, y, doubleClick)) continue;
            held = child;
            return true;
        }
        return false;
    }

    @Override
    public void drag(double x, double y) {
        if (held != null) held.drag(x, y);
    }

    @Override
    public void release() {
        if (held != null) held.release();
        held = null;
    }

    @Override
    public void setArea(Area area) {
        super.setArea(area);
        scroll.setView(area);
    }

    @Override
    public ScrollArea getScroll() {
        return scroll;
    }
}
