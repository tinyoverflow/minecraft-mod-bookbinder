package me.tinyoverflow.bookbinder.api.widget;

import me.tinyoverflow.bookbinder.api.Area;
import me.tinyoverflow.bookbinder.api.Pen;

/** Empty space. Without a size it takes what is left and pushes everything after it to the end. */
public final class Spacer extends BookWidget {
    public Spacer() {
        this(0);
        setWidth(Length.FILL);
        setHeight(Length.FILL);
    }

    public Spacer(int size) {
        super(new Area(0, 0, size, size));
    }

    @Override
    public void draw(Pen pen, float delta) {}
}
