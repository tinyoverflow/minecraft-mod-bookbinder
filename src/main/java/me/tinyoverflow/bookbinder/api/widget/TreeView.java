package me.tinyoverflow.bookbinder.api.widget;

import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;
import me.tinyoverflow.bookbinder.api.Area;
import me.tinyoverflow.bookbinder.api.BookIcon;
import me.tinyoverflow.bookbinder.api.Pen;
import me.tinyoverflow.bookbinder.api.ScrollArea;
import me.tinyoverflow.bookbinder.api.SearchQuery;
import me.tinyoverflow.bookbinder.api.TextLayout;
import me.tinyoverflow.bookbinder.internal.Stacks;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;

/**
 * Entries that can have others inside, for example folders. A click opens and closes them, and one entry can be selected.
 * While the player searches, everything that was found can be seen, no matter what is open.
 * Entries are recognized with {@code equals}, so it should not depend on what is inside of them, and each one can only be there once.
 */
public final class TreeView<T> extends Container {
    /** How an entry looks. Everything except the title can be missing. */
    public static final class Node {
        private final Component title;
        private final BookIcon icon;
        private final BookIcon branchIcon;
        private final ItemStack item;
        private final String number;
        private final List<Component> tooltip;
        private final boolean branch;

        private Node(Component title, BookIcon icon, BookIcon branchIcon, ItemStack item, String number, List<Component> tooltip, boolean branch) {
            this.title = title;
            this.icon = icon;
            this.branchIcon = branchIcon;
            this.item = item;
            this.number = number;
            this.tooltip = List.copyOf(tooltip);
            this.branch = branch;
        }

        public static Node of(Component title) { return new Node(title, null, null, ItemStack.EMPTY, null, List.of(), false); }

        public Node withIcon(BookIcon icon) { return new Node(title, icon, branchIcon, item, number, tooltip, branch); }
        /** The symbol if it can be opened. Without it, that is the same one. */
        public Node withBranchIcon(BookIcon icon) { return new Node(title, this.icon, icon, item, number, tooltip, branch); }
        /** Instead of a symbol. */
        public Node withIcon(ItemStack icon) { return new Node(title, this.icon, branchIcon, icon, number, tooltip, branch); }
        /** Works at any time. Without a world Minecraft does not know its items yet, then the icon is left out. */
        public Node withIcon(ItemLike item) { return withIcon(Stacks.of(item)); }
        /** At the right edge, for example how much is inside. */
        public Node withNumber(String number) { return new Node(title, icon, branchIcon, item, number, tooltip, branch); }
        public Node withTooltip(List<Component> tooltip) { return new Node(title, icon, branchIcon, item, number, tooltip, branch); }
        /** It can be opened even if there is nothing inside, like an empty folder. Others can be opened as soon as there is something inside. */
        public Node asBranch() { return new Node(title, icon, branchIcon, item, number, tooltip, true); }

        Component getTitle() { return title; }
        boolean isBranch() { return branch; }
    }

    private static final int STEP = 9;
    /** So much is always left for an entry, no matter how deep it is. */
    private static final int NARROWEST = 110;
    private static final int ROW = 16;
    private static final int ROW_WITH_ITEM = 20;

    private final Function<T, Node> look;
    private final Function<T, ? extends Collection<T>> children;
    private final Consumer<T> select;
    private final EntryView<T> view;
    private List<T> roots = List.of();
    private Set<T> open = new HashSet<>();
    /** What was open when the rows were made. */
    private Set<T> shown = Set.of();
    private SearchQuery query = SearchQuery.EMPTY;
    private Map<T, TreeRows.Row<T>> rows = Map.of();
    private int rowHeight;
    /** Null if there is nothing to scroll to. */
    private T wanted;

    /** @param look how an entry looks
     *  @param children what is inside of an entry, in the right order. Often called, so it should be quick
     *  @param select called when the player clicks an entry */
    public TreeView(Function<T, Node> look, Function<T, ? extends Collection<T>> children, Consumer<T> select) {
        super(new Area(0, 0, 0, 0));
        this.look = look;
        this.children = children;
        this.select = select;
        view = new EntryView<T>(1, Entry::new, this::click).setPadding(0).setEntryHeight(ROW).setTooltip(it -> rows.get(it).node().tooltip);
        setWidth(Length.FILL);
        setHeight(Length.FILL);
    }

    /** The outermost entries. Call it again, or {@link #refresh}, if there is something else inside of them. */
    public void setRoots(Collection<T> roots) {
        this.roots = List.copyOf(roots);
        refresh();
    }

    /** Asks again what there is and how it looks. Keeps the scroll position, the selection and what is open. */
    public void refresh() {
        if (wanted != null) openAround(roots, wanted, 0);
        var now = TreeRows.of(roots, children, it -> Objects.requireNonNull(look.apply(it), "look"), open::contains, query);
        shown = Set.copyOf(open);
        rows = new HashMap<>();
        for (var it : now) rows.put(it.value(), it);
        view.setEntryHeight(rowHeight > 0 ? rowHeight : now.stream().anyMatch(it -> !it.node().item.isEmpty()) ? ROW_WITH_ITEM : ROW);
        view.setEntries(now.stream().map(TreeRows.Row::value).toList());
    }

    /** Whether it was found. Opens everything it is in. */
    private boolean openAround(Collection<T> values, T value, int depth) {
        if (values.contains(value)) return true;
        if (depth == TreeRows.DEEPEST) return false;
        for (T it : values) {
            if (!openAround(children.apply(it), value, depth + 1)) continue;
            open.add(it);
            return true;
        }
        return false;
    }

    /** Opens everything an entry is in, and scrolls to it. If it is not there yet, as soon as it is. */
    public void reveal(T value) {
        wanted = value;
        refresh();
    }

    /** The set stays yours. The player adds and removes entries, and you can do the same. If you keep it, the same entries are open the next time. */
    public TreeView<T> setOpen(Set<T> open) {
        if (this.open == open) return this;
        this.open = open;
        refresh();
        return this;
    }

    /** Whether the inside of an entry is shown. While the player searches, that is always the case. */
    public boolean isOpen(T value) { return !query.isEmpty() || open.contains(value); }

    /** Only shows entries with a matching title and what they are in, and highlights what was found. */
    public void setQuery(SearchQuery query) {
        if (query.equals(this.query)) return;
        this.query = query;
        refresh();
    }

    /** What is shown right now, from the top to the bottom. */
    public List<T> getEntries() {
        update();
        return view.getEntries();
    }

    /** Null without a selection. */
    public T getSelected() { return view.getSelected(); }
    /** Does not call the listener. Only entries that are shown can be selected. */
    public void setSelected(T value) { view.setSelected(value); }

    /** Without it, there is enough space for the icons. */
    public TreeView<T> setRowHeight(int height) {
        rowHeight = height;
        refresh();
        return this;
    }

    /** Called in addition to the usual listener when the player clicks the same entry twice. */
    public TreeView<T> setDoubleClick(Consumer<T> doubleClick) {
        view.setDoubleClick(doubleClick);
        return this;
    }

    /** Puts the entries on a background of their own, if the design has one. It is a little larger than the view. */
    public TreeView<T> setPanel(boolean panel) {
        view.setPanel(panel);
        return this;
    }

    /** Shown if there are no entries. */
    public void setHint(Component title, Component text) { view.setHint(title, text); }
    /** With texts that can change. */
    public void setHint(Supplier<Component> title, Supplier<Component> text) { view.setHint(title, text); }

    /** Where an entry is right now, possibly outside of the visible part. Null if it is not shown. */
    public Area getEntryArea(T value) {
        update();
        return view.getEntryArea(value);
    }

    private void click(T value) {
        boolean opens = query.isEmpty() && rows.get(value).branch();
        if (opens && !open.remove(value)) open.add(value);
        // The rows follow as soon as they are needed, because the view still works with them.
        select.accept(value);
    }

    private void update() {
        if (!open.equals(shown)) refresh();
        if (wanted == null || getArea().h() <= 0 || !rows.containsKey(wanted)) return;
        Area area = view.getEntryArea(wanted);
        view.getScroll().reveal(area.y() - getArea().y() + view.getScroll().getOffset(), area.h());
        wanted = null;
    }

    @Override
    public int getContentWidth() {
        int own = super.getContentWidth();
        return own > 0 ? own : view.getContentWidth();
    }

    @Override
    public int getMinWidth() { return view.getMinWidth(); }

    /** All entries that are shown, unless it was created with a height. */
    @Override
    public int getContentHeight(int width) {
        update();
        int own = super.getContentHeight(width);
        return own > 0 ? own : view.getContentHeight(width);
    }

    @Override
    public int getMinHeight(int width) { return view.getMinHeight(width); }

    @Override
    public List<BookWidget> getChildren() {
        update();
        return view.getChildren();
    }

    @Override
    public void draw(Pen pen, float delta) {
        update();
        view.draw(pen, delta);
    }

    @Override
    public boolean click(double x, double y, boolean isDouble) { return view.click(x, y, isDouble); }

    @Override
    public void setArea(Area area) {
        super.setArea(area);
        view.setArea(area);
    }

    @Override
    public ScrollArea getScroll() { return view.getScroll(); }

    private final class Entry extends BookWidget {
        private final T value;

        private Entry(T value) {
            super(new Area(0, 0, 0, 0));
            this.value = value;
            setWidth(Length.FILL);
            setHeight(Length.FILL);
        }

        @Override
        public void draw(Pen pen, float delta) {
            var row = rows.get(value);
            var node = row.node();
            var colors = pen.getColors();
            Area area = getArea();
            int x = area.x() + 4 + Math.min(row.depth(), Math.max(0, area.w() - NARROWEST) / STEP) * STEP;
            int middle = area.y() + area.h() / 2;
            int right = area.x() + area.w() - 5;
            if (row.branch()) {
                var arrow = isOpen(value) ? BookIcon.ARROW : BookIcon.NEXT;
                pen.icon(arrow, x + (5 - arrow.getWidth()) / 2, middle - arrow.getHeight() / 2, colors.muted());
            }
            if (node.number != null) {
                pen.textRight(node.number, right, middle - 4, colors.muted(), colors.shadow());
                right -= pen.measure(node.number) + 4;
            }
            x += STEP;
            var icon = row.branch() && node.branchIcon != null ? node.branchIcon : node.icon;
            if (!node.item.isEmpty()) {
                pen.getGraphics().fakeItem(node.item, x, middle - 8);
                x += 20;
            } else if (icon != null) {
                pen.icon(icon, x, middle - icon.getHeight() / 2, row.branch() ? colors.number() : colors.muted());
                x += icon.getWidth() + 4;
            }
            String title = TextLayout.fit(node.title.getString(), right - x, pen::measure);
            pen.marked(title, x, middle - 4, colors.text(), colors.shadow(), query);
            if (node.tooltip.isEmpty() && pen.hovers(area) && !title.equals(node.title.getString())) pen.setTooltip(List.of(node.title));
        }
    }
}
