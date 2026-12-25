package me.tinyoverflow.bookbinder.api.widget;

import java.util.List;
import me.tinyoverflow.bookbinder.api.Area;
import me.tinyoverflow.bookbinder.api.Pen;

/** A widget that consists of others. */
abstract class Container extends BookWidget {
    private BookWidget held;

    Container(Area area) {
        super(area);
    }

    /** Puts the children into their places first, because sizes can change at any time. Without the invisible ones. */
    @Override
    public abstract List<BookWidget> getChildren();

    @Override
    public void draw(Pen pen, float delta) {
        for (BookWidget child : getChildren()) child.draw(pen, delta);
    }

    @Override
    public boolean click(double x, double y, boolean doubleClick) {
        held = null;
        // The one drawn last is on top.
        for (BookWidget child : getChildren().reversed()) {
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
        BookWidget before = held;
        held = null;
        if (before != null) before.release();
    }
}
