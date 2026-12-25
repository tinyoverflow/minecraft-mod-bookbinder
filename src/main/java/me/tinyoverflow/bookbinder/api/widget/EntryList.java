package me.tinyoverflow.bookbinder.api.widget;

import java.util.List;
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

/** A list that scrolls. One entry can be selected. */
public final class EntryList<T> extends BookWidget {
    /** How an entry looks. Everything except the title can be missing. */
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

    private final ScrollArea scroll;
    private final Function<T, Entry> look;
    private final Consumer<T> select;
    private List<T> values = List.of();
    private List<Entry> entries = List.of();
    private int rowHeight = 20;
    private T selected;
    private SearchQuery query = SearchQuery.EMPTY;
    private BookWidget hint;

    public EntryList(Function<T, Entry> look, Consumer<T> select) {
        this(new Area(0, 0, 0, 0), look, select);
        setWidth(Length.FILL);
        setHeight(Length.FILL);
    }

    /** @param view the visible part, the scroll bar is at its right edge
     *  @param look how a value is shown, called by {@link #setEntries}
     *  @param select called when the player clicks an entry */
    public EntryList(Area view, Function<T, Entry> look, Consumer<T> select) {
        super(view);
        this.look = look;
        this.select = select;
        scroll = new ScrollArea(view, view.x() + view.w() - 5);
        hint = EmptyHint.nothingFound(view);
    }

    /** Keeps the scroll position and the selection, as long as the selected entry is still there. */
    public void setEntries(List<T> values) {
        this.values = List.copyOf(values);
        entries = this.values.stream().map(look).toList();
        rowHeight = entries.stream().anyMatch(it -> it.line != null) ? 24 : 20;
        if (selected != null && !this.values.contains(selected)) selected = null;
        scroll.setContent(entries.size() * rowHeight);
    }

    /** Null without a selection. */
    public T getSelected() {
        return selected;
    }

    /** Does not call the listener. */
    public void setSelected(T value) {
        selected = value != null && values.contains(value) ? value : null;
    }

    /** Highlights what was searched for. Which entries are shown is up to {@link #setEntries}. */
    public void setQuery(SearchQuery query) {
        this.query = query;
    }

    /** Shown instead of an empty list. */
    public void setHint(Component title, Component text) {
        setHint(() -> title, () -> text);
    }

    /** With texts that can change. */
    public void setHint(Supplier<Component> title, Supplier<Component> text) {
        hint = new EmptyHint(getArea(), title, text);
    }

    @Override
    public int getContentWidth() {
        int own = super.getContentWidth();
        return own > 0 ? own : 120;
    }

    @Override
    public int getMinWidth() { return 60; }

    /** All entries, unless it was created with a height. */
    @Override
    public int getContentHeight(int width) {
        int own = super.getContentHeight(width);
        return own > 0 ? own : Math.max(1, entries.size()) * rowHeight;
    }

    @Override
    public int getMinHeight(int width) { return 2 * rowHeight; }

    @Override
    public void draw(Pen pen, float delta) {
        if (entries.isEmpty()) {
            hint.draw(pen, delta);
            return;
        }
        Area view = scroll.getView();
        int width = view.w() - (scroll.canScroll() ? 9 : 0);
        scroll.draw(pen, () -> {
            for (int i = scroll.getOffset() / rowHeight; i < entries.size(); i++) {
                int y = view.y() + i * rowHeight - scroll.getOffset();
                if (y > view.y() + view.h()) break;
                drawEntry(pen, entries.get(i), new Area(view.x(), y, width, rowHeight), values.get(i).equals(selected));
            }
        });
    }

    private void drawEntry(Pen pen, Entry entry, Area area, boolean isSelected) {
        SkinColors colors = pen.getSkin().getPage();
        var g = pen.getGraphics();
        boolean hovered = pen.hovers(area);
        if (isSelected) pen.getSkin().selection(g, area.x(), area.y(), area.w(), area.h(), false);
        else if (hovered) g.fill(area.x(), area.y(), area.x() + area.w(), area.y() + area.h(), pen.getSkin().getHover());
        int x = area.x() + 6;
        if (!entry.icon.isEmpty()) {
            g.fakeItem(entry.icon, area.x() + 4, area.y() + (area.h() - 16) / 2);
            x = area.x() + 25;
        }
        int right = area.x() + area.w() - 5;
        int end = right;
        int y = area.y() + (entry.line == null ? (area.h() - 7) / 2 : 4);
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

    @Override
    public boolean click(double x, double y, boolean doubleClick) {
        int index = (int) (y - getArea().y() + scroll.getOffset()) / rowHeight;
        if (index < 0 || index >= values.size()) return false;
        selected = values.get(index);
        select.accept(selected);
        return true;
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
