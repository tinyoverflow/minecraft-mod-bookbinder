package me.tinyoverflow.bookbinder.api.widget;

import com.mojang.blaze3d.platform.cursor.CursorTypes;
import me.tinyoverflow.bookbinder.api.Animations;
import me.tinyoverflow.bookbinder.api.Area;
import me.tinyoverflow.bookbinder.api.Pen;
import me.tinyoverflow.bookbinder.internal.BookClock;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import org.joml.Quaternionf;
import org.joml.Vector2f;
import org.joml.Vector3f;

/** Something in 3D. It always fits into the area, no matter how large it is. Do not use dozens of them at once. */
public abstract sealed class ModelView extends BookWidget permits EntityView, BlockView, ItemView {
    /** As in the inventory, in degrees. */
    private static final double LOOK = 20;
    /** So far does {@link #look} go. */
    private static final double FARTHEST = LOOK * Math.PI / 2;
    private static final double PER_PIXEL = 2;
    private static final double LARGEST = 3;
    private static final double ZOOM_STEP = 1.2;
    private static final double SPIN_MILLIS = 12_000;
    private static final double SPEED = 18;
    private static final long LONGEST_FRAME = 250;
    private static final float MARGIN = 1.05f;

    /** From where it is seen at the beginning, in degrees. */
    record Angle(double turn, double tilt) {}

    private ModelMotion motion = ModelMotion.STILL;
    private ModelReader.Bounds bounds;
    /** Half of what it needs in every position it can get into. */
    private Vector2f needed;
    private Object measured;
    // Added to the angle at the beginning.
    private double turn;
    private double tilt;
    private double zoom = 1;
    private double wantedTurn;
    private double wantedTilt;
    private double wantedZoom = 1;
    private double lastX;
    private double lastY;
    private long lastFrame = -1;
    private boolean shown;

    ModelView(Area area) {
        super(area);
    }

    /** False if there is nothing to show, then the area stays empty. */
    abstract boolean hasSubject();

    /** Called once for each frame. Null if it cannot be shown now. */
    abstract EntityRenderState extract();

    /** Called after it was measured. */
    void prepare(EntityRenderState state) {}

    /** Everything the size depends on. */
    abstract Object sizeOf(EntityRenderState state);

    abstract ModelReader.Bounds boundsOf(EntityRenderState state);

    abstract Angle start();

    /** How far it can be tilted. */
    abstract double steepest();

    /** For {@link ModelMotion#FOLLOW}. */
    abstract Angle follow(EntityRenderState state, double turn, double tilt);

    public ModelView setMotion(ModelMotion motion) {
        this.motion = motion;
        remeasure();
        return this;
    }

    final void remeasure() { needed = null; }

    /** Whether the figure was visible the last time. Not if its model is broken. */
    public final boolean isShown() { return shown; }

    /** From which side it is seen, in degrees. */
    public final double getTurn() { return start().turn + wantedTurn; }

    /** 1 if everything is visible, more if the player zoomed in. */
    public final double getZoom() { return wantedZoom; }

    /** Puts it back to how it was at the beginning. */
    public final void reset() {
        // Not all the way back after several turns.
        turn = Math.IEEEremainder(turn, 360);
        wantedTurn = 0;
        wantedTilt = 0;
        wantedZoom = 1;
    }

    @Override
    public int getMinWidth() { return Math.min(16, getContentWidth()); }

    @Override
    public int getMinHeight(int width) { return Math.min(16, getContentHeight(width)); }

    @Override
    public boolean click(double x, double y, boolean doubleClick) {
        if (motion != ModelMotion.DRAG) return false;
        if (doubleClick) reset();
        lastX = x;
        lastY = y;
        return true;
    }

    @Override
    public void drag(double x, double y) {
        // Sticks to the mouse, only going back is smooth.
        turn = wantedTurn += (x - lastX) * PER_PIXEL;
        double start = start().tilt;
        tilt = wantedTilt = Math.clamp(wantedTilt + (y - lastY) * PER_PIXEL, -steepest() - start, steepest() - start);
        lastX = x;
        lastY = y;
    }

    /** At the end of the zoom the page scrolls again. */
    @Override
    public boolean scroll(double x, double y, double amount) {
        if (motion != ModelMotion.DRAG) return false;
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
        if (getArea().w() <= 0 || getArea().h() <= 0 || !hasSubject()) return;
        EntityRenderState state = extract();
        if (state == null) {
            drawUnknown(pen, getArea());
            return;
        }
        measure(state);
        prepare(state);
        shown = true;
        if (motion == ModelMotion.DRAG && pen.hovers(getArea())) pen.getGraphics().requestCursor(CursorTypes.RESIZE_ALL);

        double nowTurn = start().turn + turn;
        double nowTilt = start().tilt + tilt;
        if (motion == ModelMotion.SPIN && Animations.areEnabled()) nowTurn += BookClock.millis.getAsLong() % (long) SPIN_MILLIS / SPIN_MILLIS * 360;
        if (motion == ModelMotion.FOLLOW) {
            // While something lies above the page, the mouse is far away.
            boolean near = pen.getMouseX() > -1000;
            Angle angle = follow(state, near ? look(pen.getMouseX() - getArea().x() - getArea().w() / 2.0) : 0, near ? look(pen.getMouseY() - getArea().y() - getArea().h() / 2.0) : 0);
            nowTurn = angle.turn;
            nowTilt = angle.tilt;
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

    private void measure(EntityRenderState state) {
        Object now = sizeOf(state);
        if (now.equals(measured) && needed != null) return;
        measured = now;
        bounds = boundsOf(state);
        double turn = start().turn;
        double tilt = start().tilt;
        needed = switch (motion) {
            case STILL -> space(turn, turn, tilt, tilt);
            case FOLLOW -> {
                Angle middle = follow(state, 0, 0);
                yield space(middle.turn - FARTHEST, middle.turn + FARTHEST, middle.tilt - FARTHEST, middle.tilt + FARTHEST);
            }
            case SPIN -> space(0, 180, tilt, tilt);
            case DRAG -> space(0, 180, 0, steepest());
        };
        needed.mul(MARGIN);
    }

    /** The largest space it takes between these angles. */
    private Vector2f space(double leastTurn, double mostTurn, double leastTilt, double mostTilt) {
        var most = new Vector2f(.01f);
        Vector3f half = bounds.half();
        for (double turn = leastTurn; turn <= mostTurn; turn += 5) {
            double sin = Math.abs(Math.sin(Math.toRadians(turn)));
            double cos = Math.abs(Math.cos(Math.toRadians(turn)));
            double wide = half.x * cos + half.z * sin;
            double deep = half.x * sin + half.z * cos;
            for (double tilt = leastTilt; tilt <= mostTilt; tilt += 5) {
                most.max(new Vector2f((float) wide, (float) (half.y * Math.abs(Math.cos(Math.toRadians(tilt))) + deep * Math.abs(Math.sin(Math.toRadians(tilt))))));
            }
        }
        return most;
    }

    static void drawUnknown(Pen pen, Area area) {
        pen.text("?", area.x() + (area.w() - pen.measure("?")) / 2, area.y() + area.h() / 2 - 4, pen.getColors().muted());
    }
}
