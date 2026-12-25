package me.tinyoverflow.bookbinder.api;

import me.tinyoverflow.bookbinder.internal.BookClock;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * A bar that always moves softly to its value. On request it also shows what was lost, for example for health:
 * the lost part turns white from the right, stays for a second and runs out. Keep one object for each thing you show, it remembers the last value. Works in books, in the HUD and in the world.
 */
public final class ProgressBar {
    private static final double LOSS = .25;
    private static final double PAUSE = 1;
    private static final double RUN_OUT = .25;
    private static final double GAIN = .8;
    private static final long LONGEST_FRAME = 250;

    private boolean animated = true;
    private boolean showsLoss;
    private boolean started;
    private double from;
    private double goal;
    private double shown;
    private double sinceChange;
    private double lostFrom;
    private double lost;
    private double sinceLoss;
    private long lastFrame = -1;
    private boolean moving;
    private boolean changed;

    /** From 0 to 1. The first value appears at once. */
    public void setValue(double share) {
        double value = Double.isNaN(share) ? 0 : Math.clamp(share, 0, 1);
        if (started && value == goal) return;
        double goalBefore = goal;
        goal = value;
        if (!started || !isAnimated()) {
            started = true;
            from = shown = lostFrom = lost = value;
            return;
        }
        // A value that changes all the time would never get past a soft start.
        moving = shown != goalBefore;
        from = shown;
        sinceChange = 0;
        changed = true;
        if (value < shown) {
            lostFrom = lost;
            sinceLoss = 0;
        }
    }

    private boolean isAnimated() {
        return animated && Animations.areEnabled();
    }

    /** Without animations every value appears at once. If the player turned all of them off, this cannot turn them on. */
    public void setAnimated(boolean animated) {
        this.animated = animated;
        if (!animated) finish();
    }

    private void finish() {
        from = shown = lostFrom = lost = goal;
    }

    /** Whether the lost part turns white first. Off by default, then the bar only shrinks. */
    public void setShowsLoss(boolean showsLoss) {
        this.showsLoss = showsLoss;
        if (!showsLoss) lostFrom = lost = shown;
    }

    /** End of the colored part. */
    public double getShown() { return shown; }

    /** End of the white part, never less than {@link #getShown}. */
    public double getLost() { return lost; }

    /** Only needed if you draw the bar yourself, {@link #draw} takes care of the time. */
    public void step(double seconds) {
        if (!isAnimated()) {
            finish();
            return;
        }
        sinceChange += seconds;
        sinceLoss += seconds;
        double share = sinceChange / (goal < from ? LOSS : GAIN);
        shown = share >= 1 ? goal : from + (goal - from) * (moving ? 1 - (1 - share) * (1 - share) : BookClock.ease(share));
        if (!showsLoss) {
            lost = shown;
            return;
        }
        double gone = (sinceLoss - LOSS - PAUSE) / RUN_OUT;
        lost = gone >= 1 ? shown : Math.max(shown, lostFrom + (shown - lostFrom) * BookClock.ease(gone));
    }

    /** At least 3 high. The light and dark edges are added to the color. */
    public void draw(GuiGraphicsExtractor g, int x, int y, int w, int h, BookColor color) {
        tick();
        Skins.active().bar(g, x, y, w, h, shown, lost, color);
    }

    void tick() {
        long now = BookClock.millis.getAsLong();
        // Without this, a change that happened while the bar was hidden would be over before anyone sees it.
        if (changed && now - lastFrame > LONGEST_FRAME) lastFrame = now;
        changed = false;
        if (lastFrame >= 0) step(Math.clamp(now - lastFrame, 0, LONGEST_FRAME) / 1000.0);
        lastFrame = now;
    }
}
