package me.tinyoverflow.bookbinder.api.widget;

import java.util.function.Supplier;
import me.tinyoverflow.bookbinder.api.Area;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A single block in 3D as it looks in the world, for example a burning furnace. At the beginning you see its north side.
 * Doors, beds and the like consist of two blocks, so it only shows one half. Water and lava have no model.
 */
public final class BlockView extends ModelView {
    /** As in the slots of the inventory. */
    static final Angle START = new Angle(45, 30);
    static final double STEEPEST = 90;

    private final Supplier<BlockState> block;

    /** 60 x 60 pixels. Use {@link #setWidth} and {@link #setHeight} for another size. */
    public BlockView(Supplier<BlockState> block) {
        this(new Area(0, 0, 60, 60), block);
    }

    public BlockView(Area area, Supplier<BlockState> block) {
        super(area);
        this.block = block;
    }

    @Override
    public BlockView setMotion(ModelMotion motion) {
        super.setMotion(motion);
        return this;
    }

    @Override
    boolean hasSubject() { return block.get() != null && !block.get().isAir(); }

    @Override
    EntityRenderState extract() { return Exhibit.of(block.get()); }

    @Override
    Object sizeOf(EntityRenderState state) { return block.get(); }

    @Override
    ModelReader.Bounds boundsOf(EntityRenderState state) { return Exhibit.boundsOf(state); }

    @Override
    Angle start() { return START; }

    @Override
    double steepest() { return STEEPEST; }

    @Override
    Angle follow(EntityRenderState state, double turn, double tilt) { return new Angle(START.turn() + turn, START.tilt() + tilt); }
}
