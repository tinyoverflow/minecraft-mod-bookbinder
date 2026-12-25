package me.tinyoverflow.bookbinder.api.widget;

import java.util.function.Supplier;
import me.tinyoverflow.bookbinder.api.Area;
import me.tinyoverflow.bookbinder.api.Pen;
import net.minecraft.world.item.ItemStack;

/** An item without a frame, 16 x 16. */
public final class ItemIcon extends BookWidget {
    private final Supplier<ItemStack> stack;

    public ItemIcon(Supplier<ItemStack> stack) {
        super(new Area(0, 0, 16, 16));
        this.stack = stack;
    }

    @Override
    public void draw(Pen pen, float delta) {
        ItemStack now = stack.get();
        if (now != null && !now.isEmpty()) pen.getGraphics().fakeItem(now, getArea().x(), getArea().y());
    }
}
