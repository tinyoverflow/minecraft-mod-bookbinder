package me.tinyoverflow.bookbinder.api.widget;

import java.util.function.BooleanSupplier;
import java.util.function.Supplier;
import me.tinyoverflow.bookbinder.api.Area;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.entity.state.ShulkerRenderState;
import org.joml.Vector3f;

/**
 * A mob or a player in 3D. Only shown in a world, before that there is a question mark.
 * For lists there is {@link EntityFace}.
 */
public final class EntityView extends ModelView {
    private static final Angle START = new Angle(30, 5);
    private static final double STEEPEST = 45;

    private final Supplier<BookEntity> entity;
    private final Figure figure = new Figure();
    private EntityCrop crop = EntityCrop.BODY;
    private BooleanSupplier outerLayer = () -> true;

    /** 60 x 80 pixels. Use {@link #setWidth} and {@link #setHeight} for another size. */
    public EntityView(Supplier<BookEntity> entity) {
        this(new Area(0, 0, 60, 80), entity);
    }

    public EntityView(Area area, Supplier<BookEntity> entity) {
        super(area);
        this.entity = entity;
    }

    public EntityView setCrop(EntityCrop crop) {
        this.crop = crop;
        remeasure();
        return this;
    }

    @Override
    public EntityView setMotion(ModelMotion motion) {
        super.setMotion(motion);
        return this;
    }

    /**
     * Whether players have the second layer of their skin, for example hats and jackets. True at the beginning.
     * Parts that someone in the world has switched off in the options of the game stay hidden.
     */
    public EntityView setOuterLayer(BooleanSupplier outerLayer) {
        this.outerLayer = outerLayer;
        return this;
    }

    @Override
    boolean hasSubject() { return entity.get() != null; }

    @Override
    EntityRenderState extract() {
        if (figure.show(entity.get())) remeasure();
        return figure.extract(outerLayer.getAsBoolean());
    }

    @Override
    Object sizeOf(EntityRenderState state) {
        // For example whether it is still a child.
        record Size(float width, float height, Object pose, boolean outer) {}
        return new Size(state.boundingBoxWidth, state.boundingBoxHeight, state instanceof LivingEntityRenderState living ? living.pose : null, outerLayer.getAsBoolean());
    }

    @Override
    ModelReader.Bounds boundsOf(EntityRenderState state) {
        var sides = ModelReader.read(state);
        // The head of a shulker is hidden in its shell.
        var bounds = ModelReader.boundsOf(crop == EntityCrop.HEAD && !(state instanceof ShulkerRenderState) ? ModelReader.headOf(sides) : sides);
        if (bounds != null) return bounds;
        float half = Math.max(.1f, state.boundingBoxWidth / 2);
        return new ModelReader.Bounds(new Vector3f(0, state.boundingBoxHeight / 2, 0), new Vector3f(half, Math.max(.1f, state.boundingBoxHeight / 2), half));
    }

    @Override
    Angle start() { return START; }

    @Override
    double steepest() { return STEEPEST; }

    @Override
    Angle follow(EntityRenderState state, double turn, double tilt) {
        // The head turns further than the body.
        if (state instanceof LivingEntityRenderState living) {
            living.yRot = (float) -turn;
            living.xRot = (float) tilt;
        }
        return new Angle(turn, tilt);
    }
}
