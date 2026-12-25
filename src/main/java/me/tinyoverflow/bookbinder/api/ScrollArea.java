package me.tinyoverflow.bookbinder.api;

import me.tinyoverflow.bookbinder.internal.BookClock;
import net.minecraft.client.Minecraft;

/** Scroll position of a visible part of a page, with a bar that can be dragged. The mouse wheel moves it smoothly. */
public final class ScrollArea {
    private static final int BAR_WIDTH = 5;
    private static final int MIN_THUMB = 12;
    /** Per second. 90 % of the way are done after 0.1 seconds. */
    private static final double SPEED = 25;
    private static final double FADE = .15;
    private static final int FADE_HEIGHT = 16;
    private static final long LONGEST_FRAME = 250;

    private Area view;
    private Area bar;
    private int overhang;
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
    private BookGround ground;

    /** @param view the visible part
     *  @param barX left edge of the scroll bar */
    public ScrollArea(Area view, int barX) {
        this.view = view;
        this.bar = new Area(barX, view.y(), BAR_WIDTH, view.h());
    }

    public Area getView() {
        return view;
    }

    /** Moves everything, the bar keeps its place in it. */
    public void setView(Area view) {
        if (view.equals(this.view)) return;
        bar = new Area(bar.x() + view.x() + view.w() - this.view.x() - this.view.w(), view.y(), BAR_WIDTH, view.h());
        this.view = view;
        setContent(content);
    }

    /** How far the content may stick out at the left and the right without being cut off. */
    public ScrollArea setOverhang(int overhang) {
        this.overhang = overhang;
        return this;
    }

    /** Only needed on {@link BookSkin#listPanel}, otherwise it is the page or the note. */
    public ScrollArea setGround(BookGround ground) {
        this.ground = ground;
        return this;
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

    /** Where it is moving to. */
    public int getTarget() {
        return (int) target;
    }

    /** Moves smoothly until that part of the content is visible, but not further than necessary. */
    public void reveal(int top, int height) {
        if (top < target) target = Math.clamp(top, 0, getMax());
        else if (top + height > target + view.h()) target = Math.clamp(top + height - view.h(), 0, getMax());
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

    /** How much the content fades out at the top, from 0 to 1. */
    public double getFadeAbove() { return above; }

    public double getFadeBelow() { return below; }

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
        boolean animated = Animations.areEnabled();
        if (!animated) offset = target;
        offset += (target - offset) * (1 - Math.exp(-SPEED * seconds));
        if (Math.abs(target - offset) < .1) offset = target;
        // Depends on where it is going, so everything is visible when the end is reached.
        double change = stepped && animated ? seconds / FADE : 1;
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
     * Draws the content, fades it out where more follows, and draws the bar. The content has to subtract {@link #getOffset} from its position,
     * everything outside of the view is cut off.
     */
    public void draw(Pen pen, Runnable drawContent) {
        step();
        double scale = Minecraft.getInstance().getWindow().getGuiScale();
        var pose = pen.getGraphics().pose();
        pen.clip(new Area(view.x() - overhang, view.y(), view.w() + 2 * overhang, view.h()), () -> {
            pose.pushMatrix();
            // The offset is a whole number, the rest makes slow movements smooth. Whole pixels of the window stay sharp.
            pose.translate(0, (float) (-Math.round((offset - getOffset()) * scale) / scale));
            drawContent.run();
            pose.popMatrix();
        });
        drawEdges(pen);
    }

    /** Only fades out the edges and draws the bar, after the content. */
    public void draw(Pen pen) {
        step();
        drawEdges(pen);
    }

    private void drawEdges(Pen pen) {
        fade(pen, above, true);
        fade(pen, below, false);
        if (canScroll()) pen.getSkin().scrollbar(pen.getGraphics(), bar.x(), view.y(), view.h(), thumbTop(), thumbHeight());
    }

    /** Covers the content with the ground, so it seems to go on below the paper. */
    private void fade(Pen pen, double strength, boolean top) {
        if (strength <= 0) return;
        int height = Math.min(FADE_HEIGHT, view.h() / 2);
        for (int row = 0; row < height; row++) {
            int y = top ? view.y() + row : view.y() + view.h() - 1 - row;
            double cover = BookClock.ease(1 - (double) row / height) * BookClock.ease(strength);
            // A small book ends between two pixels of the window. One more row and column cover what is left there.
            boolean edge = row == 0;
            pen.getSkin().cover(pen.getGraphics(), view.x() - overhang - 1, edge && top ? y - 1 : y, view.w() + 2 * overhang + 2, edge ? 2 : 1, ground == null ? pen.getGround() : ground, cover);
        }
    }

    private int thumbHeight() {
        return Math.clamp((long) view.h() * view.h() / Math.max(1, content), Math.min(MIN_THUMB, view.h()), view.h());
    }

    private int thumbTop() {
        return view.y() + (canScroll() ? (int) ((view.h() - thumbHeight()) * offset / getMax()) : 0);
    }
}
