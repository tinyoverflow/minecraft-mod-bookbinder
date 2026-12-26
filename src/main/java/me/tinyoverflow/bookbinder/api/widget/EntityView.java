package me.tinyoverflow.bookbinder.api.widget;

import com.mojang.blaze3d.platform.cursor.CursorTypes;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;
import me.tinyoverflow.bookbinder.api.Animations;
import me.tinyoverflow.bookbinder.api.Area;
import me.tinyoverflow.bookbinder.api.Pen;
import me.tinyoverflow.bookbinder.internal.BookClock;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.entity.state.ShulkerRenderState;
import org.joml.Quaternionf;
import org.joml.Vector2f;
import org.joml.Vector3f;

/**
 * A mob or a player in 3D. It always fits into the area, no matter how large it is. Only shown in a world, before that there is a question mark.
 * Do not use dozens of them at once, for lists there is {@link EntityFace}.
 */
public final class EntityView extends BookWidget {
    private static final double TURN = 30;
    private static final double TILT = 5;
    /** As in the inventory, in degrees. */
    private static final double LOOK = 20;
    private static final double STEEPEST = 45;
    private static final double PER_PIXEL = 2;
    private static final double LARGEST = 3;
    private static final double ZOOM_STEP = 1.2;
    private static final double SPIN_MILLIS = 12_000;
    private static final double SPEED = 18;
    private static final long LONGEST_FRAME = 250;
    private static final float MARGIN = 1.05f;

    private final Supplier<BookEntity> entity;
    private EntityCrop crop = EntityCrop.BODY;
    private EntityMotion motion = EntityMotion.STILL;
    private BooleanSupplier outerLayer = () -> true;
    private final Figure figure = new Figure();
    private ModelReader.Bounds bounds;
    /** Half of what it needs in every position it can get into. */
    private Vector2f needed;
    /** Everything the size of the figure depends on, for example whether it is still a child. */
    private Object measured;
    private double turn = TURN;
    private double tilt = TILT;
    private double zoom = 1;
    private double wantedTurn = TURN;
    private double wantedTilt = TILT;
    private double wantedZoom = 1;
    private double lastX;
    private double lastY;
    private long lastFrame = -1;
    private boolean shown;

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
        needed = null;
        return this;
    }

    public EntityView setMotion(EntityMotion motion) {
        this.motion = motion;
        needed = null;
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

    /** Whether the figure was visible the last time. Not without a world, and not if its model is broken. */
    public boolean isShown() { return shown; }

    /** How far the player turned it, in degrees. */
    public double getTurn() { return wantedTurn; }

    /** 1 if everything is visible, more if the player zoomed in. */
    public double getZoom() { return wantedZoom; }

    /** Puts it back to how it was at the beginning. */
    public void reset() {
        // Not all the way back after several turns.
        turn = TURN + Math.IEEEremainder(turn - TURN, 360);
        wantedTurn = TURN;
        wantedTilt = TILT;
        wantedZoom = 1;
    }

    @Override
    public int getMinWidth() { return Math.min(16, getContentWidth()); }

    @Override
    public int getMinHeight(int width) { return Math.min(16, getContentHeight(width)); }

    @Override
    public boolean click(double x, double y, boolean doubleClick) {
        if (motion != EntityMotion.DRAG) return false;
        if (doubleClick) reset();
        lastX = x;
        lastY = y;
        return true;
    }

    @Override
    public void drag(double x, double y) {
        // Sticks to the mouse, only going back is smooth.
        turn = wantedTurn += (x - lastX) * PER_PIXEL;
        tilt = wantedTilt = Math.clamp(wantedTilt + (y - lastY) * PER_PIXEL, -STEEPEST, STEEPEST);
        lastX = x;
        lastY = y;
    }

    /** At the end of the zoom the page scrolls again. */
    @Override
    public boolean scroll(double x, double y, double amount) {
        if (motion != EntityMotion.DRAG) return false;
        double before = wantedZoom;
        wantedZoom = Math.clamp(wantedZoom * Math.pow(ZOOM_STEP, amount), 1, LARGEST);
        return wantedZoom != before;
    }

    private void step() {
        long now = BookClock.millis.getAsLong();
        double share = lastFrame < 0 || !Animations.areEnabled() ? 1 : 1 - Math.exp(-SPEED * Math.clamp(now - lastFrame, 0, LONGEST_FRAME) / 1000.0);
        lastFrame = now;
        turn += (wantedTurn - turn) * share;
        tilt += (wantedTilt - tilt) * share;
        zoom += (wantedZoom - zoom) * share;
    }

    @Override
    public void draw(Pen pen, float delta) {
        step();
        shown = false;
        BookEntity who = entity.get();
        if (who == null || getArea().w() <= 0 || getArea().h() <= 0) return;
        if (figure.show(who)) measured = null;
        boolean outer = outerLayer.getAsBoolean();
        EntityRenderState state = figure.extract(outer);
        if (state == null) {
            drawUnknown(pen, getArea());
            return;
        }
        measure(state, outer);
        shown = true;
        if (motion == EntityMotion.DRAG && pen.hovers(getArea())) pen.getGraphics().requestCursor(CursorTypes.RESIZE_ALL);

        double nowTurn = turn;
        double nowTilt = tilt;
        if (motion == EntityMotion.SPIN && Animations.areEnabled()) nowTurn += BookClock.millis.getAsLong() % (long) SPIN_MILLIS / SPIN_MILLIS * 360;
        if (motion == EntityMotion.FOLLOW) {
            nowTurn = nowTilt = 0;
            // While something lies above the page, the mouse is far away.
            if (pen.getMouseX() > -1000) {
                nowTurn = look(pen.getMouseX() - getArea().x() - getArea().w() / 2.0);
                nowTilt = look(pen.getMouseY() - getArea().y() - getArea().h() / 2.0);
            }
            if (state instanceof LivingEntityRenderState living) {
                living.yRot = (float) -nowTurn;
                living.xRot = (float) nowTilt;
            }
        }
        float scale = (float) (zoom * Math.min(getArea().w() / 2.0 / needed.x, getArea().h() / 2.0 / needed.y));
        // The game looks at it from behind and upside down.
        var rotation = new Quaternionf().rotateX((float) Math.PI).rotateX((float) Math.toRadians(nowTilt)).rotateY((float) Math.toRadians(nowTurn));
        pen.clip(getArea(), () -> draw(pen, state, scale, rotation));
    }

    private static double look(double distance) {
        return Math.atan(distance / 40) * LOOK;
    }

    /** The game does not know about the position and the size of the book here, and only about whole pixels. */
    private void draw(Pen pen, EntityRenderState state, float scale, Quaternionf rotation) {
        var g = pen.getGraphics();
        var pose = g.pose();
        var from = pose.transformPosition(new Vector2f(getArea().x(), getArea().y()));
        var to = pose.transformPosition(new Vector2f(getArea().x() + getArea().w(), getArea().y() + getArea().h()));
        int x0 = (int) Math.floor(from.x);
        int y0 = (int) Math.floor(from.y);
        int x1 = (int) Math.ceil(to.x);
        int y1 = (int) Math.ceil(to.y);
        float size = scale * pose.m00();
        var place = rotation.transform(new Vector3f(bounds.middle())).negate();
        place.add(((from.x + to.x) - (x0 + x1)) / 2 / size, ((from.y + to.y) - (y0 + y1)) / 2 / size, 0);
        g.entity(state, size, place, rotation.mul(Figure.front(state)), null, x0, y0, x1, y1);
    }

    private void measure(EntityRenderState state, boolean outer) {
        record Size(float width, float height, Object pose, boolean outer) {}
        var now = new Size(state.boundingBoxWidth, state.boundingBoxHeight, state instanceof LivingEntityRenderState living ? living.pose : null, outer);
        if (now.equals(measured) && needed != null) return;
        measured = now;
        var sides = ModelReader.read(state);
        // The head of a shulker is hidden in its shell.
        bounds = ModelReader.boundsOf(crop == EntityCrop.HEAD && !(state instanceof ShulkerRenderState) ? ModelReader.headOf(sides) : sides);
        // Items and blocks do not have such a model.
        if (bounds == null) {
            float half = Math.max(.1f, state.boundingBoxWidth / 2);
            bounds = new ModelReader.Bounds(new Vector3f(0, state.boundingBoxHeight / 2, 0), new Vector3f(half, Math.max(.1f, state.boundingBoxHeight / 2), half));
        }
        needed = switch (motion) {
            case STILL -> space(TURN, TURN, TILT);
            case FOLLOW -> space(0, 90 * LOOK * Math.PI / 180, 90 * LOOK * Math.PI / 180);
            case SPIN -> space(0, 180, TILT);
            case DRAG -> space(0, 180, STEEPEST);
        };
        needed.mul(MARGIN);
    }

    /** The largest space it takes between these angles. To the other side it is the same. */
    private Vector2f space(double leastTurn, double mostTurn, double mostTilt) {
        var most = new Vector2f(.01f);
        Vector3f half = bounds.half();
        for (double turn = leastTurn; turn <= mostTurn; turn += 5) {
            double sin = Math.abs(Math.sin(Math.toRadians(turn)));
            double cos = Math.abs(Math.cos(Math.toRadians(turn)));
            double wide = half.x * cos + half.z * sin;
            double deep = half.x * sin + half.z * cos;
            for (double tilt = 0; tilt <= mostTilt; tilt += 5) {
                most.max(new Vector2f((float) wide, (float) (half.y * Math.cos(Math.toRadians(tilt)) + deep * Math.sin(Math.toRadians(tilt)))));
            }
        }
        return most;
    }

    static void drawUnknown(Pen pen, Area area) {
        pen.text("?", area.x() + (area.w() - pen.measure("?")) / 2, area.y() + area.h() / 2 - 4, pen.getColors().muted());
    }
}
