package me.tinyoverflow.bookbinder.internal;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;
import me.tinyoverflow.bookbinder.api.Area;
import me.tinyoverflow.bookbinder.api.Pen;
import me.tinyoverflow.bookbinder.api.ScrollArea;
import me.tinyoverflow.bookbinder.api.widget.BookOverlay;
import me.tinyoverflow.bookbinder.api.widget.BookWidget;
import me.tinyoverflow.bookbinder.api.widget.EmptyHint;
import me.tinyoverflow.bookbinder.api.widget.SearchField;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/** A note with all items and a field to search in them. */
public final class ItemSheet extends BookOverlay {
    private static final int WIDTH = 176;
    private static final int HEIGHT = 150;
    private static final int COLUMNS = 7;
    private static final int STEP = 22;

    private final Supplier<Area> anchor;
    private final Supplier<Item> value;
    private final Consumer<Item> choose;
    private SearchField search;
    private ScrollArea scroll;
    private List<ItemIndex.Entry> found = List.of();

    public ItemSheet(Supplier<Area> anchor, Supplier<Item> value, Consumer<Item> choose) {
        this.anchor = anchor;
        this.value = value;
        this.choose = choose;
    }

    @Override
    protected void opened() {
        Area from = anchor.get();
        Area area = BookLayout.keepInside(new Area(from.x(), from.y() + from.h() + 2, WIDTH, HEIGHT));
        setArea(area);
        search = new SearchField(new Area(area.x() + 7, area.y() + 7, WIDTH - 14, 16), Component.translatable("bookbinder.search.items"), query -> find());
        scroll = new ScrollArea(new Area(area.x() + 7, area.y() + 27, WIDTH - 14, 116), area.x() + WIDTH - 12);
        find();
    }

    private void find() {
        found = Stacks.ready(Items.STONE) ? ItemIndex.find(search.getText()) : List.of();
        scroll.reset();
        scroll.setContent(Math.ceilDiv(found.size(), COLUMNS) * STEP);
    }

    public List<ItemIndex.Entry> getFound() {
        return found;
    }

    @Override
    public void draw(Pen pen, float delta) {
        Area area = getArea();
        int height = (int) Math.round(area.h() * getProgress());
        if (height < 2) return;
        // The shadow of the note is outside of it.
        pen.getSkin().note(pen.getGraphics(), area.x(), area.y(), area.w(), height, 2);
        pen.clip(new Area(area.x(), area.y(), area.w(), height), () -> drawContent(pen, delta));
    }

    private void drawContent(Pen pen, float delta) {
        search.draw(pen, delta);
        if (found.isEmpty()) {
            boolean ready = Stacks.ready(Items.STONE);
            Area view = scroll.getView();
            new EmptyHint(view, Component.translatable("bookbinder.search.none"), Component.translatable(ready ? "bookbinder.search.other" : "bookbinder.items.unknown")).draw(pen, delta);
            return;
        }
        scroll.draw(pen, () -> {
            for (int i = scroll.getOffset() / STEP * COLUMNS; i < found.size(); i++) {
                Area slot = slot(i);
                if (slot.y() > scroll.getView().y() + scroll.getView().h()) break;
                drawItem(pen, found.get(i), slot);
            }
        });
    }

    private Area slot(int index) {
        Area view = scroll.getView();
        return new Area(view.x() + index % COLUMNS * STEP, view.y() + index / COLUMNS * STEP - scroll.getOffset(), 20, 20);
    }

    private void drawItem(Pen pen, ItemIndex.Entry entry, Area slot) {
        var g = pen.getGraphics();
        if (entry.item() == value.get()) pen.getSkin().selection(g, slot.x(), slot.y(), slot.w(), slot.h(), false);
        g.fakeItem(Stacks.of(entry.item()), slot.x() + 2, slot.y() + 2);
        if (!pen.hovers(slot)) return;
        g.fill(slot.x(), slot.y(), slot.x() + slot.w(), slot.y() + slot.h(), pen.getSkin().getHover());
        pen.setTooltip(List.of(Component.literal(entry.name()), Component.literal(entry.id().toString()).withStyle(ChatFormatting.GRAY)));
    }

    @Override
    public boolean click(double x, double y, boolean doubleClick) {
        if (search.getArea().contains(x, y)) return search.click(x, y, doubleClick);
        Area view = scroll.getView();
        if (!view.contains(x, y)) return false;
        int index = (int) (y - view.y() + scroll.getOffset()) / STEP * COLUMNS + (int) (x - view.x()) / STEP;
        if (index >= found.size() || !slot(index).contains(x, y)) return false;
        choose.accept(found.get(index).item());
        close();
        return true;
    }

    @Override
    public ScrollArea getScroll() {
        return scroll;
    }

    @Override
    public List<BookWidget> getChildren() {
        return search == null ? List.of() : List.of(search);
    }
}
