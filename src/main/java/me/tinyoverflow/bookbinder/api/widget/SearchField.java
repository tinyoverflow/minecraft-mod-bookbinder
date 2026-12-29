package me.tinyoverflow.bookbinder.api.widget;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;
import me.tinyoverflow.bookbinder.api.Area;
import me.tinyoverflow.bookbinder.api.BookIcon;
import me.tinyoverflow.bookbinder.api.SearchQuery;
import me.tinyoverflow.bookbinder.internal.FoldSheet;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;

/** Field to search with. It has the focus whenever its page is open, so the player can type right away. Best as high as an {@link IconButton}. */
public final class SearchField extends TextInput {
    private static final int LENGTH = 64;

    private static final class Text {
        private String value = "";
    }

    public SearchField(Component hint, Consumer<SearchQuery> change) {
        this(new Area(0, 0, 176, IconButton.SIZE), hint, change);
        setWidth(Length.FILL);
    }

    /** @param change called with every letter */
    public SearchField(Area area, Component hint, Consumer<SearchQuery> change) {
        this(area, hint, change, new Text());
    }

    private SearchField(Area area, Component hint, Consumer<SearchQuery> change, Text text) {
        super(area, hint, () -> text.value, typed -> {
            text.value = typed;
            change.accept(SearchQuery.of(typed));
        });
        setMaxLength(LENGTH);
        setIcon(BookIcon.SEARCH);
        setHome();
        var clear = new InputButton(BookIcon.CROSS, null, () -> setText("")).setRemoves();
        clear.setVisible(() -> !getText().isEmpty());
        addButton(clear);
    }

    /**
     * Adds a symbol at the right that opens the fields to sort by. The note stays open, so the player can try them.
     * Choosing the same field again turns the order around.
     */
    public SearchField setSorting(List<SortField> fields, Supplier<SortOrder> order, Consumer<SortOrder> change) {
        var all = List.copyOf(fields);
        var sheet = new FoldSheet(() -> new Area(getArea().x(), getArea().y() + getArea().h() + 1, getArea().w(), 0), all::size,
            i -> all.get(i).name.getString(),
            i -> order.get().field() != i ? null : order.get().descending() ? BookIcon.DESCENDING : BookIcon.ASCENDING,
            i -> change.accept(new SortOrder(i, order.get().field() == i ? !order.get().descending() : all.get(i).descendingFirst)), true);
        addButton(new InputButton(BookIcon.SORT, () -> {
            int field = order.get().field();
            var name = Component.translatable("bookbinder.sort");
            return field < 0 || field >= all.size() ? name : name.append(": ").append(all.get(field).name);
        }, sheet));
        return this;
    }

    public SearchQuery getQuery() {
        return SearchQuery.of(getText());
    }

    @Override
    public int getMinWidth() { return 60; }

    /** Escape clears the field first. */
    @Override
    public boolean key(KeyEvent event) {
        if (!event.isEscape() || getText().isEmpty()) return super.key(event);
        setText("");
        return true;
    }
}
