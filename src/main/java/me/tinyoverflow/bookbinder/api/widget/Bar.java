package me.tinyoverflow.bookbinder.api.widget;

import java.util.function.DoubleSupplier;
import java.util.function.Supplier;
import me.tinyoverflow.bookbinder.api.Area;
import me.tinyoverflow.bookbinder.api.BookColor;
import me.tinyoverflow.bookbinder.api.Pen;
import me.tinyoverflow.bookbinder.api.ProgressBar;

/** A {@link ProgressBar} on a page. */
public final class Bar extends BookWidget {
    private final ProgressBar bar = new ProgressBar();
    private final DoubleSupplier value;
    private final Supplier<BookColor> color;

    /** @param value from 0 to 1 */
    public Bar(DoubleSupplier value, Supplier<BookColor> color) {
        super(new Area(0, 0, 60, 7));
        this.value = value;
        this.color = color;
        setWidth(Length.FILL);
    }

    /** See {@link ProgressBar#setShowsLoss}. */
    public Bar setShowsLoss(boolean showsLoss) {
        bar.setShowsLoss(showsLoss);
        return this;
    }

    @Override
    public int getMinWidth() { return 10; }

    @Override
    public void draw(Pen pen, float delta) {
        Area area = getArea();
        bar.setValue(Math.clamp(value.getAsDouble(), 0, 1));
        bar.draw(pen.getGraphics(), area.x(), area.y(), area.w(), area.h(), color.get());
    }
}
