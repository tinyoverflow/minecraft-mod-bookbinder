package me.tinyoverflow.bookbinder.api.widget;

import java.util.function.Supplier;
import me.tinyoverflow.bookbinder.api.Area;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.item.ItemStack;

/** An item in 3D, as in an item frame, with its enchantments, colors and so on. For slots and lists there is {@link ItemIcon}. */
public final class ItemView extends ModelView {
    private static final Angle FLAT = new Angle(30, 5);

    private final Supplier<ItemStack> item;
    /** A copy, because others can change theirs. */
    private ItemStack measured = ItemStack.EMPTY;
    private Object size = new Object();
    private boolean solid;

    /** 60 x 60 pixels. Use {@link #setWidth} and {@link #setHeight} for another size. */
    public ItemView(Supplier<ItemStack> item) {
        this(new Area(0, 0, 60, 60), item);
    }

    public ItemView(Area area, Supplier<ItemStack> item) {
        super(area);
        this.item = item;
    }

    @Override
    public ItemView setMotion(ModelMotion motion) {
        super.setMotion(motion);
        return this;
    }

    @Override
    boolean hasSubject() { return item.get() != null && !item.get().isEmpty(); }

    @Override
    EntityRenderState extract() {
        ItemStack stack = item.get();
        var state = Exhibit.of(stack);
        if (state != null) solid = state.item.usesBlockLight();
        if (!ItemStack.isSameItemSameComponents(stack, measured)) {
            measured = stack.copy();
            size = new Object();
        }
        return state;
    }

    @Override
    Object sizeOf(EntityRenderState state) { return size; }

    @Override
    ModelReader.Bounds boundsOf(EntityRenderState state) { return Exhibit.boundsOf(state); }

    /** Blocks are seen from above, like in the inventory. */
    @Override
    Angle start() { return solid ? BlockView.START : FLAT; }

    @Override
    double steepest() { return BlockView.STEEPEST; }

    @Override
    Angle follow(EntityRenderState state, double turn, double tilt) {
        return solid ? new Angle(BlockView.START.turn() + turn, BlockView.START.tilt() + tilt) : new Angle(turn, tilt);
    }
}
