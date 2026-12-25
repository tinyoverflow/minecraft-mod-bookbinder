package me.tinyoverflow.bookbinder.api;

import me.tinyoverflow.bookbinder.internal.BookClock;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * A bar that shows what was lost: the lost part turns white from the right, stays for a second and runs out.
 * Keep one object for each thing you show, it remembers the last value. Works in books, in the HUD and in the world.
 */
public final class ProgressBar {
    private static final double LOSS = .25;
    private static final double PAUSE = 1;
    private static final double RUN_OUT = .25;
    private static final double GAIN = .8;
    private static final long LONGEST_FRAME = 250;

    private boolean animated = true;
    private boolean started;
    private double from;
    private double goal;
    private double shown;
    private double sinceChange;
    private double lostFrom;
    private double lost;
    private double sinceLoss;
    private long lastFrame = -1;

    /** From 0 to 1. The first value appears at once. */
    public void setValue(double share) {
        double value = Double.isNaN(share) ? 0 : Math.clamp(share, 0, 1);
        if (started && value == goal) return;
        goal = value;
        if (!started || !animated) {
            started = true;
            from = shown = lostFrom = lost = value;
            return;
        }
        from = shown;
        sinceChange = 0;
        if (value < shown) {
            lostFrom = lost;
            sinceLoss = 0;
        }
    }

    /** Without animations every value appears at once. */
    public void setAnimated(boolean animated) {
        this.animated = animated;
        if (!animated) from = shown = lostFrom = lost = goal;
    }

    /** End of the colored part. */
    public double getShown() { return shown; }

    /** End of the white part, never less than {@link #getShown}. */
    public double getLost() { return lost; }

    /** Only needed if you draw the bar yourself, {@link #draw} takes care of the time. */
    public void step(double seconds) {
        sinceChange += seconds;
        sinceLoss += seconds;
        double share = sinceChange / (goal < from ? LOSS : GAIN);
        shown = share >= 1 ? goal : from + (goal - from) * BookClock.ease(share);
        double gone = (sinceLoss - LOSS - PAUSE) / RUN_OUT;
        lost = gone >= 1 ? shown : Math.max(shown, lostFrom + (shown - lostFrom) * BookClock.ease(gone));
    }

    /** At least 3 high. The color is {@code 0xRRGGBB}, see also {@link BookSkin#getProgress}. */
    public void draw(GuiGraphicsExtractor g, int x, int y, int w, int h, int color) {
        long now = BookClock.millis.getAsLong();
        if (lastFrame >= 0) step(Math.clamp(now - lastFrame, 0, LONGEST_FRAME) / 1000.0);
        lastFrame = now;
        Skins.active().bar(g, x, y, w, h, shown, lost, color);
    }
}
