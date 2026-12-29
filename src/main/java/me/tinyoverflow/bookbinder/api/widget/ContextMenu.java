package me.tinyoverflow.bookbinder.api.widget;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import me.tinyoverflow.bookbinder.api.Area;
import me.tinyoverflow.bookbinder.api.BookIcon;
import me.tinyoverflow.bookbinder.api.Pen;
import me.tinyoverflow.bookbinder.api.ScrollArea;
import me.tinyoverflow.bookbinder.api.TextLayout;
import me.tinyoverflow.bookbinder.internal.BookLayout;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;

/**
 * What the player can do with something they have clicked with the right mouse button. It opens next to the mouse.
 * {@link TreeView}, {@link EntryView} and {@link DataGrid} have one already, see {@link TreeView#setMenu}. For a widget of your own, return it from
 * {@link BookWidget#getOverlay} and open it in {@link BookWidget#rightClick}.
 */
public final class ContextMenu extends BookOverlay {
    /** Something the player can choose. */
    public static final class Entry {
        private final Component label;
        private final Runnable click;
        /** Null for an entry that does something itself. */
        private final List<Entry> inside;
        private final BookIcon icon;
        private final BooleanSupplier enabled;
        private final boolean removes;
        private final boolean line;

        private Entry(Component label, Runnable click, List<Entry> inside, BookIcon icon, BooleanSupplier enabled, boolean removes, boolean line) {
            this.label = label;
            this.click = click;
            this.inside = inside;
            this.icon = icon;
            this.enabled = enabled;
            this.removes = removes;
            this.line = line;
        }

        /** @param click called after the menu has closed, so it can open something else */
        public static Entry of(Component label, Runnable click) { return new Entry(label, click, null, null, () -> true, false, false); }
        /** Leads to more entries. */
        public static Entry of(Component label, List<Entry> inside) { return new Entry(label, null, List.copyOf(inside), null, () -> !inside.isEmpty(), false, false); }

        public Component getLabel() { return label; }
        public boolean isEnabled() { return enabled.getAsBoolean(); }

        public Entry withIcon(BookIcon icon) { return new Entry(label, click, inside, icon, enabled, removes, line); }
        /** Entries that make no sense right now should still be there, so the others keep their places. Asked all the time. */
        public Entry withEnabled(BooleanSupplier enabled) { return new Entry(label, click, inside, icon, enabled, removes, line); }
        /** Red, for something that deletes. */
        public Entry withRemoves() { return new Entry(label, click, inside, icon, enabled, true, line); }
        /** With a line above it, to separate it from the others. */
        public Entry withLine() { return new Entry(label, click, inside, icon, enabled, removes, true); }
    }

    /** A menu that is about to open. Add what the player can do. Without any entries, it stays closed. */
    public static final class Opening<T> {
        private final T value;
        private final List<Entry> entries = new ArrayList<>();

        private Opening(T value) {
            this.value = value;
        }

        /** What the player has clicked, null for the empty space next to all entries. */
        public T getValue() { return value; }

        public Opening<T> add(Entry entry) {
            entries.add(entry);
            return this;
        }
    }

    private static final int ROW = 16;
    private static final int LINE = 5;
    private static final int PADDING = 3;
    private static final int SIDE = 8;
    private static final int ICON = 16;
    private static final int ARROW = 12;
    private static final int LEAST = 70;
    private static final int MOST = 220;
    /** Between the menu and the edge of the screen. */
    private static final int MARGIN = 4;

    private double x;
    private double y;
    private List<Entry> entries = List.of();
    private ScrollArea scroll = new ScrollArea(getArea(), 0);
    /** For players who use the keyboard, -1 without one. */
    private int marked = -1;
    private double lastX;
    private double lastY;

    /** Opens it at the mouse. False without any entries. */
    public boolean open(double x, double y, List<Entry> entries) {
        if (entries.isEmpty()) return false;
        hide();
        this.x = x;
        this.y = y;
        this.entries = List.copyOf(entries);
        open();
        return true;
    }

    <T> boolean open(double x, double y, T value, Consumer<Opening<T>> fill) {
        var opening = new Opening<>(value);
        fill.accept(opening);
        return open(x, y, opening.entries);
    }

    /** What can be chosen right now. */
    public List<Entry> getEntries() { return entries; }

    /** Where an entry is right now. */
    public Area getEntryArea(int index) {
        return new Area(getArea().x(), getArea().y() + PADDING + top(index) - scroll.getOffset(), getArea().w(), ROW);
    }

    private boolean hasLine(int index) { return index > 0 && entries.get(index).line; }

    private int top(int index) {
        int top = 0;
        for (int i = 0; i < index; i++) top += ROW + (hasLine(i) ? LINE : 0);
        return index < entries.size() && hasLine(index) ? top + LINE : top;
    }

    private int textStart() { return SIDE + (entries.stream().anyMatch(it -> it.icon != null) ? ICON : 0); }

    private int textEnd() { return SIDE + (entries.stream().anyMatch(it -> it.inside != null) ? ARROW : 0); }

    @Override
    protected void opened() {
        var font = Minecraft.getInstance().font;
        int width = Math.clamp(entries.stream().mapToInt(it -> font.width(it.label)).max().orElse(0) + textStart() + textEnd(), LEAST, MOST);
        Area screen = BookLayout.screen();
        int content = top(entries.size());
        int height = Math.min(content + 2 * PADDING, screen.h() - 2 * MARGIN);
        if (height < content + 2 * PADDING) width += 6;
        // At the other side of the mouse if there is no space.
        double left = x + width > screen.x() + screen.w() - MARGIN ? x - width : x;
        double top = y + height > screen.y() + screen.h() - MARGIN ? y - height : y;
        setArea(BookLayout.keepOnScreen(new Area((int) left, (int) top, width, height), MARGIN));
        scroll = new ScrollArea(new Area(getArea().x(), getArea().y() + PADDING, width, height - 2 * PADDING), getArea().x() + width - 7);
        scroll.setContent(content);
        marked = -1;
    }

    private void show(List<Entry> entries) {
        this.entries = entries;
        opened();
    }

    private void choose(Entry entry) {
        if (entry.inside == null) {
            close();
            entry.click.run();
            return;
        }
        var before = entries;
        var inside = new ArrayList<Entry>();
        inside.add(new Entry(entry.label, null, before, BookIcon.PREVIOUS, () -> true, false, false));
        entry.inside.forEach(it -> inside.add(inside.size() == 1 ? it.withLine() : it));
        show(List.copyOf(inside));
    }

    /** The first one of an open branch leads back. */
    private void use(Entry entry) {
        if (entry.inside != null && entry.icon == BookIcon.PREVIOUS) show(entry.inside);
        else choose(entry);
    }

    @Override
    protected Area getSource() { return new Area((int) x, (int) y, 0, 0); }

    @Override
    public void draw(Pen pen, float delta) {
        Area area = getArea();
        int height = (int) Math.round(area.h() * getUnfolded());
        if (height < 2) return;
        if (pen.getMouseX() != lastX || pen.getMouseY() != lastY) marked = -1;
        lastX = pen.getMouseX();
        lastY = pen.getMouseY();
        pen.getSkin().note(pen.getGraphics(), area.x(), area.y(), area.w(), height, 2);
        pen.clip(new Area(area.x(), area.y(), area.w(), height), () -> scroll.draw(pen, () -> {
            for (int i = 0; i < entries.size(); i++) drawEntry(pen, i);
        }));
    }

    private void drawEntry(Pen pen, int index) {
        var entry = entries.get(index);
        Area area = getEntryArea(index);
        var colors = pen.getSkin().getPage();
        var g = pen.getGraphics();
        if (hasLine(index)) pen.line(area.x() + SIDE - 2, area.y() - LINE / 2 - 1, area.w() - 2 * SIDE + 4, colors.line());
        boolean enabled = entry.isEnabled();
        boolean hovered = isOpen() && pen.hovers(area);
        if (enabled && (hovered && marked < 0 || marked == index)) g.fill(area.x() + 2, area.y(), area.x() + area.w() - 2, area.y() + ROW, pen.getSkin().getHover());
        int color = !enabled ? colors.muted() : entry.removes ? pen.getSkin().getNo() : colors.text();
        int middle = area.y() + ROW / 2;
        if (entry.icon != null) pen.icon(entry.icon, area.x() + SIDE + (9 - entry.icon.getWidth()) / 2, middle - entry.icon.getHeight() / 2, enabled && !entry.removes ? colors.number() : color);
        String text = TextLayout.fit(entry.label.getString(), area.w() - textStart() - textEnd(), pen::measure);
        pen.text(text, area.x() + textStart(), middle - 4, color, colors.shadow());
        if (entry.inside != null && entry.icon != BookIcon.PREVIOUS) pen.icon(BookIcon.NEXT, area.x() + area.w() - SIDE - 3, middle - 2, colors.muted());
        if (hovered && !text.equals(entry.label.getString())) pen.setTooltip(List.of(entry.label));
    }

    @Override
    public boolean click(double x, double y, boolean doubleClick) {
        for (int i = 0; i < entries.size(); i++) {
            if (!getEntryArea(i).contains(x, y) || !entries.get(i).isEnabled()) continue;
            use(entries.get(i));
            return true;
        }
        return false;
    }

    /** The arrows and Enter work too. */
    @Override
    public boolean key(KeyEvent event) {
        if (!isOpen()) return false;
        if (event.isConfirmation() && marked >= 0 && entries.get(marked).isEnabled()) {
            use(entries.get(marked));
            return true;
        }
        int step = event.isDown() ? 1 : event.isUp() ? -1 : 0;
        if (step == 0 || entries.stream().noneMatch(Entry::isEnabled)) return false;
        int next = marked < 0 && step < 0 ? 0 : marked;
        do next = Math.floorMod(next + step, entries.size());
        while (!entries.get(next).isEnabled());
        marked = next;
        scroll.reveal(top(marked), ROW);
        return true;
    }

    @Override
    public ScrollArea getScroll() { return scroll; }
}
