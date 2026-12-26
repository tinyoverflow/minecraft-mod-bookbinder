package me.tinyoverflow.bookbinder.api.widget;

import me.tinyoverflow.bookbinder.api.Area;
import me.tinyoverflow.bookbinder.api.Pen;

/** Dots between a name and a number in a {@link Row}, as in a table of contents. It takes the space that is left. */
public final class Leader extends BookWidget {
    public Leader() {
        super(new Area(0, 0, 0, 9));
        setWidth(Length.FILL);
    }

    @Override
    public void draw(Pen pen, float delta) {
        Area area = getArea();
        pen.leader(area.x(), area.x() + area.w() - 1, area.y() + 1 + (area.h() - 9) / 2 + 6);
    }
}
