package me.tinyoverflow.bookbinder.api.widget;

import java.util.function.Supplier;
import me.tinyoverflow.bookbinder.api.Area;
import me.tinyoverflow.bookbinder.api.Pen;
import net.minecraft.world.item.ItemStack;

/** An item without a frame, 16 x 16 or a multiple of it. */
public final class ItemIcon extends BookWidget {
    private final Supplier<ItemStack> stack;
    private final int scale;

    public ItemIcon(Supplier<ItemStack> stack) {
        this(stack, 1);
    }

    /** @param scale 2 for twice the size */
    public ItemIcon(Supplier<ItemStack> stack, int scale) {
        super(new Area(0, 0, 16 * scale, 16 * scale));
        this.stack = stack;
        this.scale = scale;
    }

    @Override
    public void draw(Pen pen, float delta) {
        ItemStack now = stack.get();
        if (now == null || now.isEmpty()) return;
        var pose = pen.getGraphics().pose();
        pose.pushMatrix();
        pose.translate(getArea().x(), getArea().y());
        pose.scale(scale, scale);
        pen.getGraphics().fakeItem(now, 0, 0);
        pose.popMatrix();
    }
}
