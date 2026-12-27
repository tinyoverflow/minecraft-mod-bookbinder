package me.tinyoverflow.bookbinder.api.widget;

import java.util.List;
import java.util.function.Supplier;
import me.tinyoverflow.bookbinder.api.Area;
import me.tinyoverflow.bookbinder.api.Pen;
import me.tinyoverflow.bookbinder.api.SegmentedBar;

/** A {@link SegmentedBar} on a page. */
public final class SegmentBar extends BookWidget {
    private final SegmentedBar bar = new SegmentedBar();
    private final Supplier<List<SegmentedBar.Segment>> segments;

    public SegmentBar(Supplier<List<SegmentedBar.Segment>> segments) {
        super(new Area(0, 0, 60, 5));
        this.segments = segments;
        setWidth(Length.FILL);
    }

    @Override
    public int getMinWidth() { return 10; }

    @Override
    public void draw(Pen pen, float delta) {
        Area area = getArea();
        bar.setSegments(segments.get());
        bar.draw(pen.getGraphics(), area.x(), area.y(), area.w(), area.h());
    }
}
