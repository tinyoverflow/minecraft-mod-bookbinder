package me.tinyoverflow.bookbinder.api.widget;

import me.tinyoverflow.bookbinder.api.Area;
import me.tinyoverflow.bookbinder.api.Pen;

/** A thin line from left to right, for example below the heading of a section. */
public final class Line extends BookWidget {
    public Line() {
        super(new Area(0, 0, 0, 1));
        setWidth(Length.FILL);
    }

    @Override
    public void draw(Pen pen, float delta) {
        pen.line(getArea().x(), getArea().y(), getArea().w(), pen.getColors().line());
    }
}
