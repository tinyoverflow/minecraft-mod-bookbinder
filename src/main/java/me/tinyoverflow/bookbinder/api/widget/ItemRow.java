package me.tinyoverflow.bookbinder.api.widget;

import java.util.function.Consumer;
import java.util.function.Supplier;
import me.tinyoverflow.bookbinder.api.Pen;
import me.tinyoverflow.bookbinder.internal.ItemSheet;
import me.tinyoverflow.bookbinder.internal.Stacks;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;

/** An item, chosen from all of them. The search finds names and ids and forgives typos. */
public final class ItemRow extends SettingRow {
    private final Supplier<Item> value;
    private final ItemSheet sheet;

    public ItemRow(Component title, Supplier<Item> value, Consumer<Item> change) {
        this(0, 0, title, value, change);
    }

    public ItemRow(int x, int y, Component title, Supplier<Item> value, Consumer<Item> change) {
        super(x, y, HEIGHT, title);
        this.value = value;
        sheet = new ItemSheet(this::getArea, value, change);
    }

    @Override
    public void draw(Pen pen, float delta) {
        drawTitle(pen, 7, 24);
        Item item = value.get();
        if (item != null) pen.getGraphics().fakeItem(Stacks.of(item), getArea().x() + getArea().w() - 20, getArea().y() + 2);
    }

    @Override
    public boolean click(double x, double y, boolean doubleClick) {
        sheet.open();
        return true;
    }

    @Override
    public BookOverlay getOverlay() {
        return sheet;
    }
}
