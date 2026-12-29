package me.tinyoverflow.bookbinder.api.widget;

import me.tinyoverflow.bookbinder.api.Animations;
import me.tinyoverflow.bookbinder.api.Area;
import me.tinyoverflow.bookbinder.api.Fade;
import me.tinyoverflow.bookbinder.api.Pen;
import me.tinyoverflow.bookbinder.internal.BookClock;
import org.jetbrains.annotations.ApiStatus;

/**
 * Something that opens above the pages. Until it closes it gets all input, a click next to it or Escape closes it.
 * The widget that opens it returns it from {@link BookWidget#getOverlay}. Put your own widgets into a {@link Popover}, only
 * there they get the keyboard and can open something themselves.
 */
@ApiStatus.NonExtendable
public abstract class BookOverlay extends BookWidget {
    private static final double UNFOLDING = 165;
    private static final double FADING = 240;
    /** How large it is when it begins to fade in. */
    private static final double SMALL = .7;
    /** How far it swings beyond its size. */
    private static final double SWING = 1.4;
    /** Minecraft's limit. */
    private static final long DOUBLE_CLICK = 250;

    private boolean open;
    private double from;
    private long since;

    protected BookOverlay() {
        super(new Area(0, 0, 0, 0));
    }

    /** Sets the area and everything else for a fresh start. */
    protected abstract void opened();

    public final void open() {
        if (open) return;
        opened();
        turn(true);
    }

    public final void close() {
        if (open) turn(false);
    }

    /** Closes without an animation. */
    public final void hide() {
        open = false;
        from = 0;
    }

    private void turn(boolean open) {
        from = share();
        since = BookClock.millis.getAsLong();
        this.open = open;
    }

    public final boolean isOpen() {
        return open;
    }

    /** Also true while it is closing. */
    public final boolean isShowing() {
        return open || share() > 0;
    }

    private double share() {
        if (!Animations.areEnabled()) return open ? 1 : 0;
        if (!open && from == 0) return 0;
        double moved = (BookClock.millis.getAsLong() - since) / (BookClock.unfolds.getAsBoolean() ? UNFOLDING : FADING);
        return Math.clamp(open ? from + moved : from - moved, 0, 1);
    }

    /** How far it is open, from 0 to 1. Starts and ends softly. */
    public final double getProgress() {
        return BookClock.ease(share());
    }

    /** How much of its height is there, from 0 to 1. Always 1 if the player wants notes to fade in instead. */
    protected final double getUnfolded() { return BookClock.unfolds.getAsBoolean() ? getProgress() : 1; }

    /** Where it comes from, for example the button that opens it. */
    protected Area getSource() { return getArea(); }

    /** Draws it, also while it opens or closes. */
    @ApiStatus.Internal
    public final void drawMoving(Pen pen, float delta) {
        double share = share();
        if (share <= 0) return;
        if (share >= 1 || BookClock.unfolds.getAsBoolean()) {
            draw(pen, delta);
            return;
        }
        Area area = getArea();
        Area source = getSource();
        float x = (float) Math.clamp(source.x() + source.w() / 2.0, area.x(), area.x() + area.w());
        float y = (float) Math.clamp(source.y() + source.h() / 2.0, area.y(), area.y() + area.h());
        // Size and transparency together, otherwise nobody would see that it grows.
        double left = share - 1;
        double shown = 1 + (SWING + 1) * left * left * left + SWING * left * left;
        var pose = pen.getGraphics().pose();
        pose.pushMatrix();
        pose.translate(x, y).scale((float) (SMALL + (1 - SMALL) * shown)).translate(-x, -y);
        Fade.draw(pen.getGraphics(), shown, faded -> {
            var inside = new Pen(faded, pen.getFont(), pen.getSkin(), pen.getMouseX(), pen.getMouseY());
            inside.setGround(pen.getGround());
            draw(inside, delta);
        });
        pose.popMatrix();
    }

    /** False shortly after opening. Otherwise a double click on a button would also hit what it has just opened. */
    public final boolean acceptsClick(boolean doubleClick) {
        return open && share() >= 1 && !(doubleClick && BookClock.millis.getAsLong() - since <= DOUBLE_CLICK);
    }

    /** Whether everything behind it becomes darker. */
    public boolean dims() {
        return false;
    }
}
