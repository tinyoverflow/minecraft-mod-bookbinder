package me.tinyoverflow.bookbinder.api.widget;

import java.util.ArrayList;
import java.util.List;
import me.tinyoverflow.bookbinder.api.Area;
import me.tinyoverflow.bookbinder.api.Pen;
import me.tinyoverflow.bookbinder.api.ScrollArea;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Widgets below each other. It can scroll if there are too many. */
public final class Column extends Container {
    private static final Logger LOGGER = LoggerFactory.getLogger("Bookbinder");
    /** Scroll bar and the space next to it. */
    private static final int BAR = 9;

    private final int gap;
    private final List<BookWidget> widgets = new ArrayList<>();
    private Align align = Align.START;
    private ScrollArea scroll;
    private boolean warned;

    /** @param gap distance between two widgets */
    public Column(int gap) {
        this(new Area(0, 0, 0, 0), gap);
        setWidth(Length.FILL);
    }

    public Column(Area area, int gap) {
        super(area);
        this.gap = gap;
    }

    /** With too many widgets it makes room for a scroll bar. Inside of another column it takes the space that is left. */
    public Column setScrolling() {
        if (scroll != null) return this;
        scroll = new ScrollArea(getArea(), getArea().x() + getArea().w() - 5);
        if (super.getContentHeight(0) == 0) setHeight(Length.FILL);
        return this;
    }

    public Column add(BookWidget widget) {
        widgets.add(widget);
        return this;
    }

    /** Replaces everything and keeps the scroll position, as far as it still exists. */
    public Column setWidgets(List<? extends BookWidget> widgets) {
        var copy = List.copyOf(widgets);
        this.widgets.clear();
        this.widgets.addAll(copy);
        return this;
    }

    /** For widgets that are narrower than the column. */
    public Column setAlign(Align align) {
        this.align = align;
        return this;
    }

    private List<BookWidget> visible() {
        return widgets.stream().filter(BookWidget::isVisible).toList();
    }

    private static int widthOf(BookWidget widget, int room) {
        return widget.getWidth().across(widget.getContentWidth(), room);
    }

    private int[] heights(List<BookWidget> visible, int width, int room) {
        return LinearLayout.distribute(visible.stream().map(it -> {
            int w = widthOf(it, width);
            return new LinearLayout.Part(it.getHeight(), it.getContentHeight(w), it.getMinHeight(w));
        }).toList(), room, gap, scroll == null);
    }

    private int total(int[] heights) {
        int total = gap * Math.max(0, heights.length - 1);
        for (int height : heights) total += height;
        return total;
    }

    @Override
    public int getContentWidth() {
        return visible().stream().mapToInt(BookWidget::wantedWidth).max().orElse(0);
    }

    @Override
    public int getMinWidth() {
        return visible().stream().mapToInt(it -> it.getWidth().wanted(it.getMinWidth())).max().orElse(0);
    }

    @Override
    public int getContentHeight(int width) {
        int own = super.getContentHeight(width);
        if (own > 0) return own;
        return total(visible().stream().mapToInt(it -> it.wantedHeight(widthOf(it, width))).toArray());
    }

    @Override
    public int getMinHeight(int width) {
        if (scroll != null) return 20;
        return total(visible().stream().mapToInt(it -> it.getHeight().wanted(it.getMinHeight(widthOf(it, width)))).toArray());
    }

    @Override
    public List<BookWidget> getChildren() {
        Area area = getArea();
        var visible = visible();
        int width = area.w();
        int[] heights = heights(visible, width, area.h());
        if (scroll != null) {
            if (total(heights) > area.h()) heights = heights(visible, width = Math.max(0, width - BAR), area.h());
            scroll.setContent(total(heights));
        }
        int y = area.y() - (scroll == null ? 0 : scroll.getOffset());
        for (int i = 0; i < heights.length; i++) {
            BookWidget widget = visible.get(i);
            int w = widthOf(widget, width);
            widget.setArea(new Area(area.x() + align.offset(width, w), y, w, heights[i]));
            y += heights[i] + gap;
        }
        return visible;
    }

    @Override
    public void draw(Pen pen, float delta) {
        Area area = getArea();
        var children = getChildren();
        if (scroll != null) {
            scroll.draw(pen, () -> {
                // Scrolling moves on while drawing.
                for (BookWidget child : getChildren()) {
                    if (child.getArea().y() < area.y() + area.h() + 1 && child.getArea().y() + child.getArea().h() >= area.y()) child.draw(pen, delta);
                }
            });
            return;
        }
        int over = children.isEmpty() ? 0 : children.getLast().getArea().y() + children.getLast().getArea().h() - area.y() - area.h();
        if (over <= 0) {
            super.draw(pen, delta);
            return;
        }
        if (!warned) LOGGER.warn("A column is {} pixels too low for its widgets, use setScrolling: {}", over, children.stream().map(it -> it.getClass().getSimpleName()).toList());
        warned = true;
        pen.clip(area, () -> super.draw(pen, delta));
    }

    @Override
    public void setArea(Area area) {
        super.setArea(area);
        if (scroll != null) scroll.setView(area);
    }

    /** Null if it does not scroll. */
    @Override
    public ScrollArea getScroll() {
        return scroll;
    }
}
