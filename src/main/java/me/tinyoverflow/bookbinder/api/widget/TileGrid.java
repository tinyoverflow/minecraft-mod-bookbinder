package me.tinyoverflow.bookbinder.api.widget;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;
import me.tinyoverflow.bookbinder.api.Area;
import me.tinyoverflow.bookbinder.api.Pen;
import me.tinyoverflow.bookbinder.api.ScrollArea;
import net.minecraft.network.chat.Component;

/**
 * Entries next to each other, each made of widgets of your choice, for example an {@link ItemIcon} above a {@link TextLine}.
 * It scrolls, and one entry can be selected. With one column it is a list. All entries have the same size.
 */
public final class TileGrid<T> extends Container {
    /** Scroll bar and the space next to it. */
    private static final int BAR = 9;

    private final ScrollArea scroll;
    private final int columns;
    private final Function<T, ? extends BookWidget> look;
    private final Consumer<T> select;
    private List<T> values = List.of();
    /** Null until an entry becomes visible, because there can be thousands. */
    private BookWidget[] tiles = {};
    private int gap = 1;
    private int padding = 2;
    private int tileHeight;
    private T selected;
    private Function<T, List<Component>> tooltip = value -> List.of();
    private BookWidget hint = EmptyHint.nothingFound(getArea());

    /** @param look creates the widgets of an entry, usually a {@link Column} or {@link Row}. They should read values that can change while drawing
     *  @param select called when the player clicks an entry, but not if a widget in it takes the click */
    public TileGrid(int columns, Function<T, ? extends BookWidget> look, Consumer<T> select) {
        this(new Area(0, 0, 0, 0), columns, look, select);
        setWidth(Length.FILL);
        setHeight(Length.FILL);
    }

    /** @param view the visible part, the scroll bar is at its right edge */
    public TileGrid(Area view, int columns, Function<T, ? extends BookWidget> look, Consumer<T> select) {
        super(view);
        if (columns < 1) throw new IllegalArgumentException("Impossible number of columns: " + columns);
        this.columns = columns;
        this.look = look;
        this.select = select;
        scroll = new ScrollArea(view, view.x() + view.w() - 5);
    }

    /** Entries that stay keep their widgets. Keeps the scroll position and the selection too, as long as they still exist. */
    public void setEntries(List<T> values) {
        var before = new HashMap<T, Deque<BookWidget>>();
        for (int i = 0; i < tiles.length; i++) if (tiles[i] != null) before.computeIfAbsent(this.values.get(i), it -> new ArrayDeque<>()).add(tiles[i]);
        this.values = List.copyOf(values);
        tiles = new BookWidget[values.size()];
        for (int i = 0; i < tiles.length; i++) {
            var known = before.get(this.values.get(i));
            // The same entry can be there twice, but a widget only has one place.
            if (known != null) tiles[i] = known.poll();
        }
        if (selected != null && !this.values.contains(selected)) selected = null;
        if (getArea().w() > 0) layout(getArea().w());
    }

    /** Null without a selection. */
    public T getSelected() { return selected; }

    /** Does not call the listener. */
    public void setSelected(T value) { selected = value != null && values.contains(value) ? value : null; }

    /** Distance between two entries, 1 if you do not change it. */
    public TileGrid<T> setGap(int gap) {
        this.gap = gap;
        return this;
    }

    /** Distance between the edge of an entry and its widgets, 2 if you do not change it. */
    public TileGrid<T> setPadding(int padding) {
        this.padding = padding;
        return this;
    }

    /** Without it, all entries are as high as the first one needs. */
    public TileGrid<T> setTileHeight(int height) {
        tileHeight = height;
        return this;
    }

    /** Shown next to the mouse, unless a widget in the entry shows its own. */
    public TileGrid<T> setTooltip(Function<T, List<Component>> tooltip) {
        this.tooltip = tooltip;
        return this;
    }

    /** Shown instead of an empty grid. */
    public void setHint(Supplier<Component> title, Supplier<Component> text) {
        hint = new EmptyHint(getArea(), title, text);
    }

    private BookWidget tile(int index) {
        if (tiles[index] == null) tiles[index] = Objects.requireNonNull(look.apply(values.get(index)), "look");
        return tiles[index];
    }

    /** Position and size of the tiles, relative to the corner of the content. */
    private record Tiles(int left, int width, int height, int gap, int rows) {
        int step() { return height + gap; }
        int total() { return Math.max(0, rows * step() - gap); }
    }

    private Tiles tiles(int room) {
        int width = Math.max(1, (room - gap * (columns - 1)) / columns);
        int left = Math.max(0, (room - columns * width - gap * (columns - 1)) / 2);
        int height = tileHeight > 0 ? tileHeight : values.isEmpty() ? 1 : Math.max(1, tile(0).wantedHeight(width - 2 * padding) + 2 * padding);
        return new Tiles(left, width, height, gap, Math.ceilDiv(values.size(), columns));
    }

    private Tiles layout(int width) {
        Tiles all = tiles(width);
        if (all.total() > getArea().h()) all = tiles(width - BAR);
        scroll.setContent(all.total());
        return all;
    }

    private Area areaOf(int index, Tiles all) {
        Area view = getArea();
        return new Area(view.x() + all.left + index % columns * (all.width + gap), view.y() + index / columns * all.step() - scroll.getOffset(), all.width, all.height);
    }

    @Override
    public int getContentWidth() {
        int own = super.getContentWidth();
        return own > 0 ? own : 120;
    }

    @Override
    public int getMinWidth() { return 40; }

    /** All entries, unless it was created with a height. */
    @Override
    public int getContentHeight(int width) {
        int own = super.getContentHeight(width);
        return own > 0 ? own : values.isEmpty() ? 50 : tiles(width).total();
    }

    @Override
    public int getMinHeight(int width) { return 40; }

    private List<Integer> visible(Tiles all) {
        var visible = new ArrayList<Integer>();
        int first = scroll.getOffset() / all.step() * columns;
        // One more pixel, because scrolling also stops between two of them.
        for (int i = first; i < values.size() && i / columns * all.step() <= scroll.getOffset() + getArea().h(); i++) visible.add(i);
        return visible;
    }

    /** Only the visible ones. */
    @Override
    public List<BookWidget> getChildren() {
        if (values.isEmpty() || getArea().w() <= 0) return List.of();
        Tiles all = layout(getArea().w());
        return visible(all).stream().map(i -> {
            Area area = areaOf(i, all);
            BookWidget tile = tile(i);
            tile.setArea(new Area(area.x() + padding, area.y() + padding, Math.max(0, area.w() - 2 * padding), Math.max(0, area.h() - 2 * padding)));
            return tile;
        }).toList();
    }

    @Override
    public void draw(Pen pen, float delta) {
        if (values.isEmpty()) {
            hint.draw(pen, delta);
            return;
        }
        layout(getArea().w());
        scroll.draw(pen, () -> {
            // Scrolling moves on while drawing.
            var children = getChildren();
            Tiles all = layout(getArea().w());
            var visible = visible(all);
            for (int i = 0; i < children.size(); i++) {
                T value = values.get(visible.get(i));
                Area area = areaOf(visible.get(i), all);
                boolean hovered = pen.hovers(area);
                if (value.equals(selected)) pen.getSkin().selection(pen.getGraphics(), area.x(), area.y(), area.w(), area.h(), false);
                else if (hovered) pen.getGraphics().fill(area.x(), area.y(), area.x() + area.w(), area.y() + area.h(), pen.getSkin().getHover());
                if (hovered) {
                    var lines = tooltip.apply(value);
                    if (!lines.isEmpty()) pen.setTooltip(lines);
                }
                if (children.get(i).isVisible()) children.get(i).draw(pen, delta);
            }
        });
    }

    @Override
    public boolean click(double x, double y, boolean doubleClick) {
        if (super.click(x, y, doubleClick)) return true;
        if (values.isEmpty()) return false;
        Tiles all = layout(getArea().w());
        for (int i : visible(all)) {
            if (!areaOf(i, all).contains(x, y)) continue;
            selected = values.get(i);
            select.accept(selected);
            return true;
        }
        return false;
    }

    @Override
    public void setArea(Area area) {
        super.setArea(area);
        scroll.setView(area);
        hint.setArea(area);
    }

    @Override
    public ScrollArea getScroll() {
        return scroll;
    }
}
