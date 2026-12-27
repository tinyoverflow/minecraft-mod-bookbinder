package me.tinyoverflow.bookbinder.api.widget;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.function.Supplier;
import me.tinyoverflow.bookbinder.api.Area;
import me.tinyoverflow.bookbinder.api.Pen;
import me.tinyoverflow.bookbinder.api.ScrollArea;
import me.tinyoverflow.bookbinder.internal.ItemIndex;
import me.tinyoverflow.bookbinder.internal.Stacks;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/** All items and a field to search in them. {@link ItemRow} shows it on a note. */
public final class ItemPicker extends Container {
    private static final int STEP = 22;
    private static final int SEARCH = 20;
    /** Scroll bar without the gap that the last column has anyway. */
    private static final int BAR = 5;

    private final Supplier<Item> value;
    private final Consumer<Item> change;
    private final SearchField search = new SearchField(Component.translatable("bookbinder.search.items"), query -> find());
    private final ScrollArea scroll = new ScrollArea(new Area(0, 0, 0, 0), -BAR);
    private List<ItemIndex.Entry> found = List.of();
    private boolean ready;
    private Predicate<Item> chosen;

    public ItemPicker(Supplier<Item> value, Consumer<Item> change) {
        super(new Area(0, 0, 162, 136));
        this.value = value;
        this.change = change;
        chosen = item -> item == this.value.get();
        // The best one, so the mouse is not needed. Without a search there is none.
        search.setEnter(() -> {
            if (!search.getText().isBlank() && !found.isEmpty()) this.change.accept(found.getFirst().item());
        });
    }

    /** Shown while nothing is searched for. */
    public ItemPicker setHint(Supplier<Component> hint) {
        search.setHint(hint);
        return this;
    }

    /** Which items have a frame, if it is not only the current value. */
    public ItemPicker setChosen(Predicate<Item> chosen) {
        this.chosen = chosen;
        return this;
    }

    private void find() {
        ready = Stacks.ready(Items.STONE);
        found = ready ? ItemIndex.find(search.getText()) : List.of();
        scroll.reset();
        arrange();
    }

    private int columns() {
        return Math.max(1, (getArea().w() - BAR + 2) / STEP);
    }

    private void arrange() {
        scroll.setContent(Math.ceilDiv(found.size(), columns()) * STEP);
    }

    /** Empties the field and starts at the top again. */
    public void clear() {
        search.setText("");
        find();
    }

    /** What the search has found, all items without a search. */
    public List<Item> getFound() {
        return found.stream().map(ItemIndex.Entry::item).toList();
    }

    @Override
    public int getMinWidth() { return 60; }

    @Override
    public int getMinHeight(int width) { return SEARCH + 2 * STEP; }

    @Override
    public void setArea(Area area) {
        super.setArea(area);
        scroll.setView(new Area(area.x(), area.y() + SEARCH, area.w(), Math.max(0, area.h() - SEARCH)));
        arrange();
    }

    @Override
    public List<BookWidget> getChildren() {
        search.setArea(new Area(getArea().x(), getArea().y(), getArea().w(), 16));
        return List.of(search);
    }

    @Override
    public void draw(Pen pen, float delta) {
        // Without a world Minecraft does not know its items yet.
        if (!ready && Stacks.ready(Items.STONE)) find();
        super.draw(pen, delta);
        if (found.isEmpty()) {
            new EmptyHint(scroll.getView(), Component.translatable("bookbinder.search.none"), Component.translatable(ready ? "bookbinder.search.other" : "bookbinder.items.unknown")).draw(pen, delta);
            return;
        }
        scroll.draw(pen, () -> {
            for (int i = scroll.getOffset() / STEP * columns(); i < found.size(); i++) {
                Area slot = slot(i);
                if (slot.y() > scroll.getView().y() + scroll.getView().h()) break;
                drawItem(pen, found.get(i), slot);
            }
        });
    }

    private Area slot(int index) {
        Area view = scroll.getView();
        return new Area(view.x() + index % columns() * STEP, view.y() + index / columns() * STEP - scroll.getOffset(), 20, 20);
    }

    private void drawItem(Pen pen, ItemIndex.Entry entry, Area slot) {
        var g = pen.getGraphics();
        if (chosen.test(entry.item())) pen.getSkin().selection(g, slot.x(), slot.y(), slot.w(), slot.h(), false);
        g.fakeItem(Stacks.of(entry.item()), slot.x() + 2, slot.y() + 2);
        if (!pen.hovers(slot)) return;
        g.fill(slot.x(), slot.y(), slot.x() + slot.w(), slot.y() + slot.h(), pen.getSkin().getHover());
        pen.setTooltip(List.of(Component.literal(entry.name()), Component.literal(entry.id().toString()).withStyle(ChatFormatting.GRAY)));
    }

    @Override
    public boolean click(double x, double y, boolean doubleClick) {
        Area view = scroll.getView();
        if (!view.contains(x, y)) return super.click(x, y, doubleClick);
        int column = (int) (x - view.x()) / STEP;
        int index = (int) (y - view.y() + scroll.getOffset()) / STEP * columns() + column;
        if (column >= columns() || index >= found.size() || !slot(index).contains(x, y)) return false;
        change.accept(found.get(index).item());
        return true;
    }

    @Override
    public ScrollArea getScroll() {
        return scroll;
    }
}
