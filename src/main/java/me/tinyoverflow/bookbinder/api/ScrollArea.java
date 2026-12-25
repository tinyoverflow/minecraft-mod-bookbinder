package me.tinyoverflow.bookbinder.api;

import me.tinyoverflow.bookbinder.internal.BookClock;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Scroll position of a visible part of a page, with a bar that can be dragged. The mouse wheel moves it smoothly. */
public final class ScrollArea {
    private static final int BAR_WIDTH = 5;
    private static final int MIN_THUMB = 12;
    /** Per second. 90 % of the way are done after 0.1 seconds. */
    private static final double SPEED = 25;
    private static final double FADE = .15;
    private static final int SHADOW = 12;
    private static final long LONGEST_FRAME = 250;

    private final Area view;
    private final Area bar;
    private int content;
    private double offset;
    private double target;
    private double above;
    private double below;
    private boolean stepped;
    private long lastFrame = -1;
    private boolean grabbed;
    private boolean onThumb;
    private double grabbedAt;

    /** @param view the visible part
     *  @param barX left edge of the scroll bar */
    public ScrollArea(Area view, int barX) {
        this.view = view;
        this.bar = new Area(barX, view.y(), BAR_WIDTH, view.h());
    }

    public Area getView() {
        return view;
    }

    /** Height of everything that can be scrolled. */
    public int getContent() {
        return content;
    }

    public void setContent(int content) {
        this.content = content;
        target = Math.clamp(target, 0, getMax());
        offset = Math.clamp(offset, 0, getMax());
    }

    /** How far the content is moved up right now. Also use it to find out what was clicked. */
    public int getOffset() {
        return (int) offset;
    }

    /** Jumps to a position. */
    public void setOffset(int offset) {
        this.offset = target = Math.clamp(offset, 0, getMax());
    }

    /** Moves smoothly. Several calls add up. */
    public void scrollBy(double distance) {
        target = Math.clamp(target + distance, 0, getMax());
    }

    public int getMax() {
        return Math.max(0, content - view.h());
    }

    public boolean canScroll() {
        return getMax() > 0;
    }

    public void reset() {
        offset = target = 0;
    }

    /** Strength of the shadow at the top, from 0 to 1. */
    public double getShadowAbove() { return above; }

    public double getShadowBelow() { return below; }

    /** Starts dragging if the bar is at this position. */
    public boolean grab(double x, double y) {
        if (!canScroll() || !bar.contains(x, y)) return false;
        onThumb = y >= thumbTop() && y < thumbTop() + thumbHeight();
        grabbedAt = onThumb ? y - thumbTop() : thumbHeight() / 2.0;
        grabbed = true;
        drag(y);
        return true;
    }

    public boolean drag(double y) {
        if (!grabbed) return false;
        target = Math.clamp((y - grabbedAt - view.y()) * getMax() / Math.max(1, view.h() - thumbHeight()), 0, getMax());
        // The thumb sticks to the mouse. After a click next to it, it has to get there first.
        if (onThumb) offset = target;
        return true;
    }

    public void release() {
        grabbed = false;
    }

    /** Only needed if you do not use one of the draw methods, they take care of the time. */
    public void step(double seconds) {
        offset += (target - offset) * (1 - Math.exp(-SPEED * seconds));
        if (Math.abs(target - offset) < .1) offset = target;
        // Depends on where it is going, so the shadow is gone when the end is reached.
        double change = stepped ? seconds / FADE : 1;
        above = approach(above, target > 0 ? 1 : 0, change);
        below = approach(below, target < getMax() ? 1 : 0, change);
        stepped = true;
    }

    private static double approach(double value, double goal, double change) {
        return value < goal ? Math.min(goal, value + change) : Math.max(goal, value - change);
    }

    private void step() {
        long now = BookClock.millis.getAsLong();
        step(lastFrame < 0 ? 0 : Math.clamp(now - lastFrame, 0, LONGEST_FRAME) / 1000.0);
        lastFrame = now;
    }

    /**
     * Draws the content, the shadows and the bar. The content has to subtract {@link #getOffset} from its position,
     * everything outside of the view is cut off.
     */
    public void draw(Pen pen, Runnable drawContent) {
        step();
        double scale = Minecraft.getInstance().getWindow().getGuiScale();
        var pose = pen.getGraphics().pose();
        pen.clip(view, () -> {
            pose.pushMatrix();
            // The offset is a whole number, the rest makes slow movements smooth. Whole pixels of the window stay sharp.
            pose.translate(0, (float) (-Math.round((offset - getOffset()) * scale) / scale));
            drawContent.run();
            pose.popMatrix();
        });
        drawEdges(pen);
    }

    /** Only draws the shadows and the bar, after the content. */
    public void draw(Pen pen) {
        step();
        drawEdges(pen);
    }

    private void drawEdges(Pen pen) {
        shadow(pen, above, true);
        shadow(pen, below, false);
        if (canScroll()) pen.getSkin().scrollbar(pen.getGraphics(), bar.x(), view.y(), view.h(), thumbTop(), thumbHeight());
    }

    private void shadow(Pen pen, double strength, boolean top) {
        double eased = BookClock.ease(strength);
        int color = pen.getSkin().getShadow();
        int alpha = (int) ((color >>> 24) * eased);
        if (alpha == 0) return;
        GuiGraphicsExtractor g = pen.getGraphics();
        int height = Math.min(SHADOW, view.h() / 2);
        for (int row = 0; row < height; row++) {
            double left = 1 - (double) row / height;
            int y = top ? view.y() + row : view.y() + view.h() - 1 - row;
            int rgb = color & 0xffffff;
            // Ends softly at the sides, too.
            for (int side = 0; side < 4; side++) {
                int part = (int) (alpha * left * left * (side + 1) / 5) << 24 | rgb;
                g.fill(view.x() + side, y, view.x() + side + 1, y + 1, part);
                g.fill(view.x() + view.w() - side - 1, y, view.x() + view.w() - side, y + 1, part);
            }
            g.fill(view.x() + 4, y, view.x() + view.w() - 4, y + 1, (int) (alpha * left * left) << 24 | rgb);
        }
    }

    private int thumbHeight() {
        return Math.clamp((long) view.h() * view.h() / Math.max(1, content), Math.min(MIN_THUMB, view.h()), view.h());
    }

    private int thumbTop() {
        return view.y() + (canScroll() ? (int) ((view.h() - thumbHeight()) * offset / getMax()) : 0);
    }
}
