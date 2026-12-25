package io.github.tinyoverflow.bookbinder.api;

/** Scroll position of a visible part of a page, with a bar that can be dragged. */
public final class ScrollArea {
    private static final int BAR_WIDTH = 5;
    private static final int MIN_THUMB = 12;

    private final Area view;
    private final Area bar;
    private int content;
    private int offset;
    private boolean grabbed;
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
        setOffset(offset);
    }

    /** How far the content is moved up. */
    public int getOffset() {
        return offset;
    }

    public void setOffset(int offset) {
        this.offset = Math.clamp(offset, 0, getMax());
    }

    public int getMax() {
        return Math.max(0, content - view.h());
    }

    public boolean canScroll() {
        return getMax() > 0;
    }

    public void reset() {
        offset = 0;
    }

    /** Starts dragging if the bar is at this position. */
    public boolean grab(double x, double y) {
        if (!canScroll() || !bar.contains(x, y)) return false;
        boolean onThumb = y >= thumbTop() && y < thumbTop() + thumbHeight();
        grabbedAt = onThumb ? y - thumbTop() : thumbHeight() / 2.0;
        grabbed = true;
        drag(y);
        return true;
    }

    public boolean drag(double y) {
        if (!grabbed) return false;
        setOffset((int) Math.round((y - grabbedAt - view.y()) * getMax() / Math.max(1, view.h() - thumbHeight())));
        return true;
    }

    public void release() {
        grabbed = false;
    }

    public void draw(Pen pen) {
        if (canScroll()) pen.getSkin().scrollbar(pen.getGraphics(), bar.x(), view.y(), view.h(), thumbTop(), thumbHeight());
    }

    private int thumbHeight() {
        return Math.clamp((long) view.h() * view.h() / Math.max(1, content), Math.min(MIN_THUMB, view.h()), view.h());
    }

    private int thumbTop() {
        return view.y() + (canScroll() ? (view.h() - thumbHeight()) * offset / getMax() : 0);
    }
}
