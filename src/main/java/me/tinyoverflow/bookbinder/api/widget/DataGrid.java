package me.tinyoverflow.bookbinder.api.widget;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Objects;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.IntStream;
import me.tinyoverflow.bookbinder.api.Area;
import me.tinyoverflow.bookbinder.api.BookColor;
import me.tinyoverflow.bookbinder.api.BookIcon;
import me.tinyoverflow.bookbinder.api.Pen;
import me.tinyoverflow.bookbinder.api.ScrollArea;
import me.tinyoverflow.bookbinder.api.TextLayout;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/**
 * A table. The titles of the columns stay at the top while the rows scroll, and a click on them sorts.
 * Only the line below the titles is visible if you do not change it.
 */
public final class DataGrid<T> extends Container {
    /** What a column shows and how. */
    public static final class GridColumn<T> {
        private final Supplier<Component> title;
        private final Function<T, ? extends BookWidget> cell;
        private final Length width;
        private final Align align;
        private final Comparator<T> sort;
        private final boolean descendingFirst;
        private final BooleanSupplier visible;

        private GridColumn(Supplier<Component> title, Function<T, ? extends BookWidget> cell, Length width, Align align, Comparator<T> sort, boolean descendingFirst, BooleanSupplier visible) {
            this.title = title;
            this.cell = cell;
            this.width = width;
            this.align = align;
            this.sort = sort;
            this.descendingFirst = descendingFirst;
            this.visible = visible;
        }

        /** With any widget in every cell. It should read values that can change while drawing. */
        public static <T> GridColumn<T> of(Component title, Function<T, ? extends BookWidget> cell) {
            return of(() -> title, cell);
        }

        /** With a title that can change. */
        public static <T> GridColumn<T> of(Supplier<Component> title, Function<T, ? extends BookWidget> cell) {
            return new GridColumn<>(title, cell, Length.FILL, Align.START, null, false, () -> true);
        }

        public static <T> GridColumn<T> ofText(Component title, Function<T, Component> text) {
            return of(title, value -> new TextLine(() -> text.apply(value)));
        }

        /** Without it, the column takes what the others leave over. {@link Length#CONTENT} looks at the title and the first {@value DataGrid#MEASURED} rows. */
        public GridColumn<T> withWidth(Length width) { return new GridColumn<>(title, cell, width, align, sort, descendingFirst, visible); }
        /** For the title and the cells, for example {@link Align#END} for numbers. */
        public GridColumn<T> withAlign(Align align) { return new GridColumn<>(title, cell, width, align, sort, descendingFirst, visible); }
        /** Lets the player sort by this column. */
        public GridColumn<T> withSort(Comparator<T> sort) { return new GridColumn<>(title, cell, width, align, sort, descendingFirst, visible); }
        /** For amounts, where the largest is the most interesting. */
        public GridColumn<T> withDescendingFirst() { return new GridColumn<>(title, cell, width, align, sort, true, visible); }
        /** Can change at any time, for example to leave it out if there is not enough space. */
        public GridColumn<T> withVisible(BooleanSupplier visible) { return new GridColumn<>(title, cell, width, align, sort, descendingFirst, visible); }
    }

    static final int MEASURED = 50;
    /** Scroll bar and the space next to it. */
    private static final int BAR = 9;
    /** Left and right of what is in a cell. */
    private static final int PADDING = 4;
    private static final int HEADER = 13;
    private static final int ARROW = 8;
    /** Width of a column that is not visible. */
    private static final int HIDDEN = -1;

    private final ScrollArea scroll;
    private final List<GridColumn<T>> columns;
    /** Null if rows cannot be selected. */
    private final Consumer<T> select;
    private List<T> given = List.of();
    private List<T> values = List.of();
    /** Null until a row becomes visible, because there can be thousands. */
    private List<BookWidget>[] rows = newRows(0);
    private int[] contents;
    private int rowHeight;
    private T selected;
    private SortOrder order;
    private final ContextMenu menu = new ContextMenu();
    /** Null without a menu. */
    private Consumer<ContextMenu.Opening<T>> fill;
    /** Null if the columns decide alone. */
    private Comparator<T> first;
    private Consumer<T> doubleClick = value -> {};
    /** The row of the last click. Two quick clicks on different ones are not a double click. */
    private T clicked;
    private BooleanSupplier frame = () -> false;
    private BooleanSupplier headerLine = () -> true;
    private BooleanSupplier rowLines = () -> false;
    private BooleanSupplier columnLines = () -> false;
    private Supplier<BookColor> lineColor = () -> null;
    private BookWidget hint = EmptyHint.nothingFound(getArea());

    /** Only shows something. */
    public DataGrid(List<GridColumn<T>> columns) {
        this(columns, null);
    }

    /** @param select called when the player clicks a row, but not if a widget in it takes the click */
    public DataGrid(List<GridColumn<T>> columns, Consumer<T> select) {
        super(new Area(0, 0, 0, 0));
        if (columns.isEmpty()) throw new IllegalArgumentException("A table needs columns");
        this.columns = List.copyOf(columns);
        this.select = select;
        scroll = new ScrollArea(getArea(), -5);
        setWidth(Length.FILL);
        setHeight(Length.FILL);
    }

    @SuppressWarnings("unchecked")
    private static List<BookWidget>[] newRows(int size) {
        return new List[size];
    }

    /** Rows that stay keep their widgets. Keeps the order, the scroll position and the selection too, as long as they still exist. */
    public void setEntries(List<T> entries) {
        given = List.copyOf(entries);
        if (selected != null && !given.contains(selected)) selected = null;
        arrange();
    }

    private void arrange() {
        List<T> sorted = given;
        if (order != null) {
            var sort = order.descending() ? columns.get(order.field()).sort.reversed() : columns.get(order.field()).sort;
            sorted = given.stream().sorted(first == null ? sort : first.thenComparing(sort)).toList();
        }
        if (sorted.equals(values)) return;
        var before = new HashMap<T, Deque<List<BookWidget>>>();
        for (int i = 0; i < rows.length; i++) if (rows[i] != null) before.computeIfAbsent(values.get(i), it -> new ArrayDeque<>()).add(rows[i]);
        values = sorted;
        rows = newRows(values.size());
        for (int i = 0; i < rows.length; i++) {
            var known = before.get(values.get(i));
            // The same entry can be there twice, but a widget only has one place.
            if (known != null) rows[i] = known.poll();
        }
        contents = null;
        if (getArea().w() > 0) layout();
    }

    /** Null without a selection. */
    public T getSelected() { return selected; }

    /** Does not call the listener. */
    public void setSelected(T value) { selected = value != null && given.contains(value) ? value : null; }

    /** Null as long as the rows are in the order of {@link #setEntries}. */
    public SortOrder getOrder() { return order; }

    /** Sorts by a column that has {@link GridColumn#withSort}, or not at all with null. */
    public DataGrid<T> setOrder(SortOrder order) {
        if (order != null && columns.get(order.field()).sort == null) throw new IllegalArgumentException("Column " + order.field() + " cannot be sorted");
        this.order = order;
        arrange();
        return this;
    }

    /** Decides before the column that the player sorts by, and is never reversed. For example to keep folders above files. */
    public DataGrid<T> setFirst(Comparator<T> first) {
        this.first = first;
        arrange();
        return this;
    }

    /** Called in addition to the usual listener when the player clicks the same row twice. */
    public DataGrid<T> setDoubleClick(Consumer<T> doubleClick) {
        this.doubleClick = doubleClick;
        return this;
    }

    /** What the player can do with an entry they click with the right mouse button. It is selected before. The value is null next to all entries. */
    public DataGrid<T> setMenu(Consumer<ContextMenu.Opening<T>> fill) {
        this.fill = fill;
        return this;
    }

    /** What is in the table right now, from the top to the bottom. */
    public List<T> getEntries() { return values; }

    /** Where a row is right now, possibly outside of the visible part. Null if there is no such entry. */
    public Area getEntryArea(T value) {
        int index = values.indexOf(value);
        return index < 0 ? null : rowArea(index, layout());
    }

    /** Scrolls to an entry. */
    public void reveal(T value) {
        int index = values.indexOf(value);
        if (index < 0) return;
        Grid grid = layout();
        // With one more at each side, because the edges fade out.
        scroll.reveal((index - 1) * grid.step(), 3 * grid.step());
    }

    /** Around the whole table. */
    public DataGrid<T> setFrame(BooleanSupplier frame) {
        this.frame = frame;
        return this;
    }

    /** Below the titles. */
    public DataGrid<T> setHeaderLine(BooleanSupplier headerLine) {
        this.headerLine = headerLine;
        return this;
    }

    /** Between the rows. */
    public DataGrid<T> setRowLines(BooleanSupplier rowLines) {
        this.rowLines = rowLines;
        return this;
    }

    /** Between the columns. */
    public DataGrid<T> setColumnLines(BooleanSupplier columnLines) {
        this.columnLines = columnLines;
        return this;
    }

    /** For all lines and the frame. Without it, or with null, they have the color of other lines in the book. */
    public DataGrid<T> setLineColor(Supplier<BookColor> lineColor) {
        this.lineColor = lineColor;
        return this;
    }

    /** Without it, all rows are as high as the first one needs. */
    public DataGrid<T> setRowHeight(int height) {
        rowHeight = height;
        return this;
    }

    /** Shown if there are no entries. */
    public void setHint(Supplier<Component> title, Supplier<Component> text) {
        hint = new EmptyHint(getArea(), title, text);
    }

    private List<BookWidget> row(int index) {
        if (rows[index] == null) {
            T value = values.get(index);
            rows[index] = columns.stream().<BookWidget>map(it -> Objects.requireNonNull(it.cell.apply(value), "cell")).toList();
        }
        return rows[index];
    }

    /** @param left where the first column starts
     *  @param xs left edges of the columns. Between two of them and between two rows is always space for a line, so nothing moves if they are turned on */
    private record Grid(int x, int left, int width, int[] xs, int[] widths, int header, int height, int rows) {
        int step() { return height + 1; }
        boolean shows(int column) { return widths[column] != HIDDEN; }
        int total() { return Math.max(0, rows * step() - 1); }
    }

    private int header() {
        return columns.stream().allMatch(it -> !it.visible.getAsBoolean() || it.title.get().getString().isEmpty()) ? 0 : HEADER + 1;
    }

    private int titleWidth(GridColumn<T> column) {
        String title = column.title.get().getString();
        return (title.isEmpty() ? 0 : Minecraft.getInstance().font.width(title)) + (column.sort == null ? 0 : ARROW);
    }

    private int contentOf(int column) {
        if (contents == null) contents = IntStream.range(0, columns.size()).map(i -> columns.get(i).width.kind != Length.Kind.CONTENT ? 0
            : Math.max(titleWidth(columns.get(i)), IntStream.range(0, Math.min(MEASURED, values.size())).map(row -> row(row).get(i).wantedWidth()).max().orElse(0)) + 2 * PADDING).toArray();
        return contents[column];
    }

    private Grid grid(Area area, boolean bar) {
        int edge = frame.getAsBoolean() ? 1 : 0;
        int width = area.w() - (bar ? BAR : 0);
        int[] shown = IntStream.range(0, columns.size()).filter(i -> columns.get(i).visible.getAsBoolean()).toArray();
        int[] shares = LinearLayout.distribute(Arrays.stream(shown).mapToObj(i -> new LinearLayout.Part(columns.get(i).width, contentOf(i), 2 * PADDING + 10)).toList(), width - 2 * edge, 1, true);
        int[] widths = new int[columns.size()];
        Arrays.fill(widths, HIDDEN);
        int[] xs = new int[widths.length];
        int x = area.x() + edge;
        for (int i = 0; i < shown.length; i++) {
            xs[shown[i]] = x;
            widths[shown[i]] = shares[i];
            x += shares[i] + 1;
        }
        int height = rowHeight;
        if (height <= 0) {
            height = 13;
            if (!values.isEmpty()) for (int i : shown) height = Math.max(height, row(0).get(i).wantedHeight(Math.max(0, widths[i] - 2 * PADDING)) + 4);
        }
        return new Grid(area.x(), area.x() + edge, width, xs, widths, header(), height, values.size());
    }

    private Grid layout() {
        Area area = getArea();
        int edge = frame.getAsBoolean() ? 1 : 0;
        Grid grid = grid(area, false);
        Area view = new Area(area.x(), area.y() + edge + grid.header, area.w(), Math.max(0, area.h() - 2 * edge - grid.header));
        if (grid.total() > view.h()) grid = grid(area, true);
        scroll.setView(view);
        scroll.setContent(grid.total());
        return grid;
    }

    private Area rowArea(int index, Grid grid) {
        int edge = grid.left - grid.x;
        return new Area(grid.left, scroll.getView().y() + index * grid.step() - scroll.getOffset(), grid.width - 2 * edge, grid.height);
    }

    private Area titleArea(int column, Grid grid) {
        return new Area(grid.xs[column], scroll.getView().y() - grid.header, grid.widths[column], Math.max(0, grid.header - 1));
    }

    @Override
    public int getContentWidth() { return 160; }

    @Override
    public int getMinWidth() { return columns.size() * (2 * PADDING + 10); }

    /** All rows. */
    @Override
    public int getContentHeight(int width) {
        Grid grid = grid(new Area(0, 0, width, 0), false);
        return grid.header + (values.isEmpty() ? 50 : grid.total()) + (frame.getAsBoolean() ? 2 : 0);
    }

    @Override
    public int getMinHeight(int width) { return 40; }

    private int first(Grid grid) {
        return scroll.getOffset() / grid.step();
    }

    /** One more pixel, because scrolling also stops between two of them. */
    private int end(Grid grid) {
        return Math.min(values.size(), (scroll.getOffset() + scroll.getView().h()) / grid.step() + 1);
    }

    /** Only the visible ones. */
    @Override
    public List<BookWidget> getChildren() {
        if (values.isEmpty() || getArea().w() <= 0) return List.of();
        Grid grid = layout();
        var cells = new ArrayList<BookWidget>();
        for (int i = first(grid); i < end(grid); i++) {
            Area row = rowArea(i, grid);
            for (int c = 0; c < grid.xs.length; c++) {
                if (!grid.shows(c)) continue;
                BookWidget cell = row(i).get(c);
                int room = Math.max(0, grid.widths[c] - 2 * PADDING);
                int width = cell.getWidth().across(cell.getContentWidth(), room);
                int height = cell.getHeight().across(cell.getContentHeight(width), row.h());
                cell.setArea(new Area(grid.xs[c] + PADDING + columns.get(c).align.offset(room, width), row.y() + (row.h() - height) / 2, width, height));
                if (cell.isVisible()) cells.add(cell);
            }
        }
        return cells;
    }

    @Override
    public void draw(Pen pen, float delta) {
        // Texts can change at any time, but once per frame is enough.
        contents = null;
        Grid grid = layout();
        BookColor own = lineColor.get();
        int color = own == null ? pen.getSkin().getPage().line() : 0xff000000 | pen.getSkin().getColor(own);
        drawTitles(pen, grid);
        Area view = scroll.getView();
        if (values.isEmpty()) {
            hint.setArea(view);
            hint.draw(pen, delta);
        } else scroll.draw(pen, () -> drawRows(pen, delta, color));
        drawLines(pen, layout(), color);
    }

    private void drawTitles(Pen pen, Grid grid) {
        if (grid.header == 0) return;
        var colors = pen.getSkin().getPage();
        for (int i = 0; i < columns.size(); i++) {
            if (!grid.shows(i)) continue;
            var column = columns.get(i);
            Area area = titleArea(i, grid);
            boolean hovered = column.sort != null && pen.hovers(area);
            if (hovered) pen.getGraphics().fill(area.x(), area.y(), area.x() + area.w(), area.y() + area.h(), pen.getSkin().getHover());
            boolean sorted = order != null && order.field() == i;
            int arrow = sorted ? ARROW : 0;
            int room = Math.max(0, area.w() - 2 * PADDING);
            String full = column.title.get().getString();
            String title = TextLayout.fit(full, room - arrow, pen::measure);
            int width = pen.measure(title);
            int x = area.x() + PADDING + column.align.offset(room, width + arrow);
            // Numbers stay below the end of their title, so there the arrow comes first.
            boolean before = column.align == Align.END;
            pen.text(title, before ? x + arrow : x, area.y() + 3, colors.heading(), colors.shadow());
            if (sorted) pen.icon(order.descending() ? BookIcon.DESCENDING : BookIcon.ASCENDING, before ? x : x + width + 2, area.y() + 3, colors.heading());
            if (!title.equals(full) && pen.hovers(area)) pen.setTooltip(List.of(column.title.get()));
        }
    }

    private void drawRows(Pen pen, float delta, int color) {
        // Scrolling moves on while drawing.
        var cells = getChildren();
        Grid grid = layout();
        for (int i = first(grid); i < end(grid); i++) {
            Area row = rowArea(i, grid);
            if (select != null) {
                if (values.get(i).equals(selected)) pen.getSkin().selection(pen.getGraphics(), row.x(), row.y(), row.w(), row.h(), false);
                else if (pen.hovers(row)) pen.getGraphics().fill(row.x(), row.y(), row.x() + row.w(), row.y() + row.h(), pen.getSkin().getHover());
            }
            if (rowLines.getAsBoolean() && i < values.size() - 1) pen.line(row.x(), row.y() + row.h(), row.w(), color);
        }
        for (BookWidget cell : cells) cell.draw(pen, delta);
    }

    /** Those that stay while the rows scroll. */
    private void drawLines(Pen pen, Grid grid, int color) {
        Area view = scroll.getView();
        int edge = grid.left - grid.x;
        int top = view.y() - grid.header;
        int bottom = view.y() + (values.isEmpty() ? view.h() : Math.min(view.h(), grid.total()));
        var g = pen.getGraphics();
        if (headerLine.getAsBoolean() && grid.header > 0) pen.line(grid.left, view.y() - 1, grid.width - 2 * edge, color);
        if (columnLines.getAsBoolean()) for (int i = 0; i < grid.xs.length; i++) if (grid.shows(i) && grid.xs[i] > grid.left) g.fill(grid.xs[i] - 1, top, grid.xs[i], values.isEmpty() ? view.y() : bottom, color);
        if (edge == 0) return;
        pen.line(grid.x, top - 1, grid.width, color);
        pen.line(grid.x, bottom, grid.width, color);
        g.fill(grid.x, top, grid.x + 1, bottom, color);
        g.fill(grid.x + grid.width - 1, top, grid.x + grid.width, bottom, color);
    }

    @Override
    public boolean click(double x, double y, boolean doubleClick) {
        Grid grid = layout();
        for (int i = 0; i < columns.size(); i++) {
            if (!grid.shows(i) || !titleArea(i, grid).contains(x, y)) continue;
            if (columns.get(i).sort == null) return false;
            boolean again = order != null && order.field() == i;
            setOrder(new SortOrder(i, again ? !order.descending() : columns.get(i).descendingFirst));
            return true;
        }
        if (!scroll.getView().contains(x, y)) return false;
        if (super.click(x, y, doubleClick)) return true;
        if (select == null) return false;
        for (int i = first(grid); i < end(grid); i++) {
            if (!rowArea(i, grid).contains(x, y)) continue;
            T value = values.get(i);
            boolean twice = doubleClick && value.equals(clicked);
            clicked = twice ? null : value;
            selected = value;
            select.accept(value);
            if (twice) this.doubleClick.accept(value);
            return true;
        }
        return false;
    }

    @Override
    public boolean rightClick(double x, double y) {
        Grid grid = layout();
        if (fill == null || !scroll.getView().contains(x, y)) return false;
        T value = null;
        for (int i = first(grid); i < end(grid); i++) if (rowArea(i, grid).contains(x, y)) value = values.get(i);
        if (value != null && select != null) {
            selected = value;
            select.accept(value);
        }
        return menu.open(x, y, value, fill);
    }

    @Override
    public BookOverlay getOverlay() { return fill == null ? null : menu; }

    @Override
    public ScrollArea getScroll() {
        return scroll;
    }
}
