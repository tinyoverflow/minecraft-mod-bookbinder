package me.tinyoverflow.bookbinder.api.widget;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;
import me.tinyoverflow.bookbinder.api.Area;
import me.tinyoverflow.bookbinder.api.BookField;
import me.tinyoverflow.bookbinder.api.BookIcon;
import me.tinyoverflow.bookbinder.api.Pen;
import me.tinyoverflow.bookbinder.api.SearchQuery;
import me.tinyoverflow.bookbinder.internal.FieldBox;
import me.tinyoverflow.bookbinder.internal.FoldSheet;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;

/** Field to search with. It has the focus whenever its page is open, so the player can type right away. Best 16 high. */
public final class SearchField extends BookWidget {
    private static final int SYMBOL = 15;

    private final FieldBox box;
    private final Component hint;
    private List<SortField> sortFields = List.of();
    private Supplier<SortOrder> order;
    private FoldSheet sheet;

    public SearchField(Component hint, Consumer<SearchQuery> change) {
        this(new Area(0, 0, 176, 16), hint, change);
        setWidth(Length.FILL);
    }

    /** @param change called with every letter */
    public SearchField(Area area, Component hint, Consumer<SearchQuery> change) {
        super(area);
        this.hint = hint;
        box = new FieldBox(hint, 64);
        box.setResponder(text -> change.accept(SearchQuery.of(text)));
    }

    /**
     * Adds a symbol at the right that opens the fields to sort by. The note stays open, so the player can try them.
     * Choosing the same field again turns the order around.
     */
    public SearchField setSorting(List<SortField> fields, Supplier<SortOrder> order, Consumer<SortOrder> change) {
        sortFields = List.copyOf(fields);
        this.order = order;
        sheet = new FoldSheet(() -> new Area(getArea().x(), getArea().y() + getArea().h() + 1, getArea().w(), 0), sortFields::size,
            i -> sortFields.get(i).name().getString(),
            i -> order.get().field() != i ? null : order.get().descending() ? BookIcon.DESCENDING : BookIcon.ASCENDING,
            i -> change.accept(new SortOrder(i, order.get().field() == i ? !order.get().descending() : sortFields.get(i).descendingFirst())), true);
        return this;
    }

    public String getText() {
        return box.getValue();
    }

    public void setText(String text) {
        box.setValue(text);
    }

    public SearchQuery getQuery() {
        return SearchQuery.of(getText());
    }

    private Area sort() {
        Area area = getArea();
        return new Area(area.x() + area.w() - SYMBOL - 1, area.y(), sheet == null ? 0 : SYMBOL + 1, area.h());
    }

    private Area clear() {
        Area area = getArea();
        return new Area(area.x() + area.w() - SYMBOL - sort().w(), area.y(), getText().isEmpty() ? 0 : SYMBOL, area.h());
    }

    @Override
    public int getMinWidth() { return 60; }

    @Override
    public void draw(Pen pen, float delta) {
        Area area = getArea();
        var skin = pen.getSkin();
        int middle = area.y() + (area.h() - 7) / 2;
        FieldBox.background(pen, area);
        pen.icon(BookIcon.SEARCH, area.x() + 5, middle, skin.getFieldHint());
        getField();
        box.draw(pen, hint.getString(), delta);
        if (!getText().isEmpty()) {
            Area clear = clear();
            pen.icon(BookIcon.CROSS, clear.x() + 5, middle + 1, pen.hovers(clear) ? skin.getNo() : skin.getFieldHint());
        }
        if (sheet == null) return;
        Area sort = sort();
        boolean hovered = pen.hovers(sort);
        pen.icon(BookIcon.SORT, sort.x() + 4, middle, hovered || sheet.isOpen() ? skin.getField().color() : skin.getFieldHint());
        int field = order.get().field();
        if (hovered && field >= 0 && field < sortFields.size()) {
            pen.setTooltip(List.of(Component.translatable("bookbinder.sort").append(": ").append(sortFields.get(field).name())));
        }
    }

    @Override
    public boolean click(double x, double y, boolean doubleClick) {
        if (clear().contains(x, y)) {
            setText("");
            return true;
        }
        if (!sort().contains(x, y)) return false;
        sheet.open();
        return true;
    }

    /** Escape clears the field first. */
    @Override
    public boolean key(KeyEvent event) {
        if (!event.isEscape() || getText().isEmpty()) return false;
        setText("");
        return true;
    }

    @Override
    public BookField getField() {
        Area area = getArea();
        int width = area.w() - clear().w() - sort().w();
        box.place(area.x() + 16, area.y() + (area.h() - 7) / 2, area.w() - 16 - SYMBOL - sort().w());
        return new BookField(box, new Area(area.x(), area.y(), width, area.h()), () -> true, true);
    }

    @Override
    public BookOverlay getOverlay() {
        return sheet;
    }
}
