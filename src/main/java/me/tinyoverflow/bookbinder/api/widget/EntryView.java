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
import me.tinyoverflow.bookbinder.api.SearchQuery;
import me.tinyoverflow.bookbinder.api.SkinColors;
import me.tinyoverflow.bookbinder.api.TextLayout;
import me.tinyoverflow.bookbinder.internal.Stacks;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;

/**
 * Entries that scroll, and one of them can be selected. With one column it is a list, with more it is a grid.
 * An entry either has the usual look of an {@link Entry}, or is made of widgets of your choice. All entries have the same size.
 */
public final class EntryView<T> extends Container {
    /** The usual look of an entry in a list. Everything except the title can be missing. */
    public static final class Entry {
        private final Component title;
        private final ItemStack icon;
        private final Component line;
        private final String number;
        private final List<Component> tooltip;

        private Entry(Component title, ItemStack icon, Component line, String number, List<Component> tooltip) {
            this.title = title;
            this.icon = icon;
            this.line = line;
            this.number = number;
            this.tooltip = List.copyOf(tooltip);
        }

        public static Entry of(Component title) {
            return new Entry(title, ItemStack.EMPTY, null, null, List.of());
        }

        public Entry withIcon(ItemStack icon) { return new Entry(title, icon, line, number, tooltip); }
        /** Works at any time. Without a world Minecraft does not know its items yet, then the icon is left out. */
        public Entry withIcon(ItemLike item) { return withIcon(Stacks.of(item)); }
        /** Second line, smaller in meaning than the title. */
        public Entry withLine(Component line) { return new Entry(title, icon, line, number, tooltip); }
        /** At the right edge, for example an amount. */
        public Entry withNumber(String number) { return new Entry(title, icon, line, number, tooltip); }
        public Entry withTooltip(List<Component> tooltip) { return new Entry(title, icon, line, number, tooltip); }
    }

    /** Scroll bar and the space next to it. */
    private static final int BAR = 9;

    private final ScrollArea scroll;
    private final int columns;
    /** Null for the usual look. */
    private final Function<T, ? extends BookWidget> look;
    /** Null for widgets. */
    private final Function<T, Entry> usualLook;
    private List<Entry> entries = List.of();
    private final Consumer<T> select;
    private List<T> values = List.of();
    /** Null until an entry becomes visible, because there can be thousands. */
    private BookWidget[] tiles = {};
    private int gap;
    private int padding;
    private int entryHeight;
    private T selected;
    private SearchQuery query = SearchQuery.EMPTY;
    private Function<T, List<Component>> tooltip = value -> List.of();
    private BookWidget hint = EmptyHint.nothingFound(getArea());

    /** A list with the usual look.
     *  @param look how a value is shown, called by {@link #setEntries}
     *  @param select called when the player clicks an entry */
    public EntryView(Function<T, Entry> look, Consumer<T> select) {
        this(new Area(0, 0, 0, 0), look, select);
        fill();
    }

    /** @param view the visible part, the scroll bar is at its right edge */
    public EntryView(Area view, Function<T, Entry> look, Consumer<T> select) {
        this(view, 1, null, look, select, 0);
    }

    /** Entries made of widgets.
     *  @param columns 1 for a list
     *  @param look creates the widgets of an entry, usually a {@link Column} or {@link Row}. They should read values that can change while drawing
     *  @param select called when the player clicks an entry, but not if a widget in it takes the click */
    public EntryView(int columns, Function<T, ? extends BookWidget> look, Consumer<T> select) {
        this(new Area(0, 0, 0, 0), columns, look, select);
        fill();
    }

    /** @param view the visible part, the scroll bar is at its right edge */
    public EntryView(Area view, int columns, Function<T, ? extends BookWidget> look, Consumer<T> select) {
        this(view, columns, look, null, select, 2);
    }

    private EntryView(Area view, int columns, Function<T, ? extends BookWidget> look, Function<T, Entry> usualLook, Consumer<T> select, int padding) {
        super(view);
        if (columns < 1) throw new IllegalArgumentException("Impossible number of columns: " + columns);
        this.columns = columns;
        this.look = look;
        this.usualLook = usualLook;
        this.select = select;
        this.padding = padding;
        scroll = new ScrollArea(view, view.x() + view.w() - 5);
    }

    private void fill() {
        setWidth(Length.FILL);
        setHeight(Length.FILL);
    }

    /** Entries that stay keep their widgets. Keeps the scroll position and the selection too, as long as they still exist. */
    public void setEntries(List<T> values) {
        var before = new HashMap<T, Deque<BookWidget>>();
        // Those with the usual look are cheap and can look different now.
        if (look != null) for (int i = 0; i < tiles.length; i++) if (tiles[i] != null) before.computeIfAbsent(this.values.get(i), it -> new ArrayDeque<>()).add(tiles[i]);
        this.values = List.copyOf(values);
        if (usualLook != null) entries = this.values.stream().map(usualLook).toList();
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

    /** Highlights what was searched for in entries with the usual look. Widgets have their own, like {@link TextLine#setQuery}.
     *  Which entries are shown is up to {@link #setEntries}. */
    public void setQuery(SearchQuery query) {
        this.query = query;
    }

    /** Distance between two entries, 0 if you do not change it. */
    public EntryView<T> setGap(int gap) {
        this.gap = gap;
        return this;
    }

    /** Distance between the edge of an entry and what is in it. If you do not change it, 2 for widgets and otherwise 0. */
    public EntryView<T> setPadding(int padding) {
        this.padding = padding;
        return this;
    }

    /** Without it, all entries are as high as the first one needs, or with the usual look as high as its texts need. */
    public EntryView<T> setEntryHeight(int height) {
        entryHeight = height;
        return this;
    }

    /** Shown next to the mouse, unless a widget in the entry shows its own. */
    public EntryView<T> setTooltip(Function<T, List<Component>> tooltip) {
        this.tooltip = tooltip;
        return this;
    }

    /** Shown if there are no entries. */
    public void setHint(Component title, Component text) {
        setHint(() -> title, () -> text);
    }

    /** With texts that can change. */
    public void setHint(Supplier<Component> title, Supplier<Component> text) {
        hint = new EmptyHint(getArea(), title, text);
    }

    private BookWidget tile(int index) {
        if (tiles[index] == null) tiles[index] = look == null ? new UsualEntry(entries.get(index)) : Objects.requireNonNull(look.apply(values.get(index)), "look");
        return tiles[index];
    }

    private int usualHeight() {
        return (entries.stream().anyMatch(it -> it.line != null) ? 24 : 20) + 2 * padding;
    }

    /** Position and size of the tiles, relative to the corner of the content. */
    private record Tiles(int left, int width, int height, int gap, int rows) {
        int step() { return height + gap; }
        int total() { return Math.max(0, rows * step() - gap); }
    }

    private Tiles tiles(int room) {
        int width = Math.max(1, (room - gap * (columns - 1)) / columns);
        int left = Math.max(0, (room - columns * width - gap * (columns - 1)) / 2);
        int height = entryHeight > 0 ? entryHeight : values.isEmpty() ? 1 : look == null ? usualHeight() : Math.max(1, tile(0).wantedHeight(width - 2 * padding) + 2 * padding);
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

    private final class UsualEntry extends BookWidget {
        private final Entry entry;

        private UsualEntry(Entry entry) {
            super(new Area(0, 0, 0, 0));
            this.entry = entry;
        }

        @Override
        public void draw(Pen pen, float delta) {
            Area area = getArea();
            SkinColors colors = pen.getSkin().getPage();
            var g = pen.getGraphics();
            boolean hovered = pen.hovers(area);
            int x = area.x() + 6;
            if (!entry.icon.isEmpty()) {
                g.fakeItem(entry.icon, area.x() + 4, area.y() + (area.h() - 16) / 2);
                x = area.x() + 25;
            }
            int right = area.x() + area.w() - 5;
            int end = right;
            int y = area.y() + (entry.line == null ? (area.h() - 7) / 2 : (area.h() - 16) / 2);
            if (entry.number != null) {
                pen.textRight(entry.number, right, y, colors.number(), colors.shadow());
                end -= pen.measure(entry.number) + 4;
            }
            String title = TextLayout.fit(entry.title.getString(), end - x, pen::measure);
            pen.marked(title, x, y, colors.text(), colors.shadow(), query);
            boolean cut = !title.equals(entry.title.getString());
            if (entry.line != null) {
                String line = TextLayout.fit(entry.line.getString(), right - x, pen::measure);
                pen.marked(line, x, y + 10, colors.muted(), colors.shadow(), query);
                cut |= !line.equals(entry.line.getString());
            }
            if (!hovered) return;
            if (!entry.tooltip.isEmpty()) pen.setTooltip(entry.tooltip);
            else if (cut) pen.setTooltip(entry.line == null ? List.of(entry.title) : List.of(entry.title, entry.line));
        }
    }
}
