package me.tinyoverflow.bookbinder.api.widget;

import me.tinyoverflow.bookbinder.api.Animations;
import me.tinyoverflow.bookbinder.api.Area;
import me.tinyoverflow.bookbinder.internal.BookClock;
import org.jetbrains.annotations.ApiStatus;

/**
 * Something that opens above the pages. Until it closes it gets all input, a click next to it or Escape closes it.
 * The widget that opens it returns it from {@link BookWidget#getOverlay}. Put your own widgets into a {@link Popover}, only
 * there they get the keyboard and can open something themselves.
 */
@ApiStatus.NonExtendable
public abstract class BookOverlay extends BookWidget {
    private static final double DURATION = 165;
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
        double moved = (BookClock.millis.getAsLong() - since) / DURATION;
        return Math.clamp(open ? from + moved : from - moved, 0, 1);
    }

    /** How far it is open, from 0 to 1. Starts and ends softly. */
    public final double getProgress() {
        return BookClock.ease(share());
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
