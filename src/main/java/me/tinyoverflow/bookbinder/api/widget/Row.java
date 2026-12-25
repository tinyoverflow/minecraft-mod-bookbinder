package me.tinyoverflow.bookbinder.api.widget;

import java.util.ArrayList;
import java.util.List;
import me.tinyoverflow.bookbinder.api.Area;

/** Widgets next to each other. If there is too little space, texts and other flexible widgets become narrower. */
public final class Row extends Container {
    private final int gap;
    private final List<BookWidget> widgets = new ArrayList<>();
    private Align align = Align.CENTER;

    /** @param gap distance between two widgets */
    public Row(int gap) {
        this(new Area(0, 0, 0, 0), gap);
        setWidth(Length.FILL);
    }

    public Row(Area area, int gap) {
        super(area);
        this.gap = gap;
    }

    public Row add(BookWidget widget) {
        widgets.add(widget);
        return this;
    }

    /** For widgets that are lower than the row, in the middle if you do not change it. */
    public Row setAlign(Align align) {
        this.align = align;
        return this;
    }

    private List<BookWidget> visible() {
        return widgets.stream().filter(BookWidget::isVisible).toList();
    }

    private int[] widths(List<BookWidget> visible, int room) {
        return LinearLayout.distribute(visible.stream().map(it -> new LinearLayout.Part(it.getWidth(), it.getContentWidth(), it.getMinWidth())).toList(), room, gap, true);
    }

    @Override
    public int getContentWidth() {
        var visible = visible();
        return visible.stream().mapToInt(BookWidget::wantedWidth).sum() + gap * Math.max(0, visible.size() - 1);
    }

    @Override
    public int getMinWidth() {
        var visible = visible();
        return visible.stream().mapToInt(it -> it.getWidth().wanted(it.getMinWidth())).sum() + gap * Math.max(0, visible.size() - 1);
    }

    @Override
    public int getContentHeight(int width) {
        var visible = visible();
        int[] widths = widths(visible, width);
        int height = super.getContentHeight(width);
        for (int i = 0; i < widths.length; i++) height = Math.max(height, visible.get(i).wantedHeight(widths[i]));
        return height;
    }

    @Override
    public int getMinHeight(int width) {
        var visible = visible();
        int[] widths = widths(visible, width);
        int height = 0;
        for (int i = 0; i < widths.length; i++) height = Math.max(height, visible.get(i).getHeight().wanted(visible.get(i).getMinHeight(widths[i])));
        return height;
    }

    @Override
    public List<BookWidget> getChildren() {
        Area area = getArea();
        var visible = visible();
        int[] widths = widths(visible, area.w());
        int x = area.x();
        for (int i = 0; i < widths.length; i++) {
            BookWidget widget = visible.get(i);
            int height = widget.getHeight().across(widget.getContentHeight(widths[i]), area.h());
            widget.setArea(new Area(x, area.y() + align.offset(area.h(), height), widths[i], height));
            x += widths[i] + gap;
        }
        return visible;
    }
}
