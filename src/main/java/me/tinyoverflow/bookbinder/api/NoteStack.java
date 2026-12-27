package me.tinyoverflow.bookbinder.api;

import java.util.List;
import me.tinyoverflow.bookbinder.api.BookNote.Sheet;
import me.tinyoverflow.bookbinder.api.widget.BookWidget;
import me.tinyoverflow.bookbinder.internal.BookClock;
import me.tinyoverflow.bookbinder.internal.BookLayout;
import me.tinyoverflow.bookbinder.internal.BookPlace;

/** The notes of one open book: which sheet is on top, how it moves there, and where it is. */
final class NoteStack {
    /** Milliseconds for turning over. */
    private static final double TURN = 150;
    private static final long LONGEST_FRAME = 50;
    private static final int MOST = 3;
    /** Each sheet is this much further to the right and to the bottom than the one above. */
    private static final int STEP = 2;
    private static final int TOP = 14;
    /** So much is behind the book, more than the spring swings too far. */
    private static final int HIDDEN = 50;
    private static final int LINE = 10;
    /** From one tab to the next, more than any note has sheets. */
    private static final int TAB = 1_000_000;

    private final Spring slide = new Spring(0);
    private int width;
    /** At the left of the book instead of the right. */
    private boolean left;
    private float pixel = 1;
    private Sheet shown;
    /** What was on top before, only while turning over. */
    private Sheet before;
    private boolean forward;
    private long turning;
    private long lastFrame = -1;
    private boolean there;
    private boolean open;

    /**
     * @param width how much is visible next to the book, 0 for only a corner
     * @param left whether it is at the left of the book
     * @param pixel pixels of the window for one of the book
     */
    void place(int width, boolean left, float pixel) {
        this.width = width;
        this.left = left;
        this.pixel = pixel;
        if (width > 0) open = false;
        before = null;
    }

    /** As high as the pages, almost. */
    private static int height() {
        return BookLayout.height() - 30;
    }

    /** Where it lies on the page. */
    private static Area open() {
        return new Area(14, TOP, 178, height());
    }

    /** How many sheets are visible if there are {@code left} with the one on top. */
    static int count(int left) {
        return Math.clamp(left, 0, MOST);
    }

    /** @param note of the open page, or null
     *  @param tab index of the tab */
    void update(BookNote<?> note, int tab) {
        long now = BookClock.millis.getAsLong();
        Sheet top = note == null ? null : note.top(shown, tab * TAB);
        there = top != null;
        slide.setTarget(there ? 1 : 0);
        if (lastFrame < 0) slide.jumpTo(slide.getTarget());
        else slide.step(Math.clamp(now - lastFrame, 0, LONGEST_FRAME) / 1000.0);
        lastFrame = now;
        if (!there) open = false;
        if (!there || !Animations.areEnabled() || now - turning >= TURN) before = null;
        if (!there) return;
        boolean visible = open || width > 0 && slide.getValue() > .5;
        // While it is turning over only the target changes, so nothing queues up.
        if (visible && before == null && shown != null && !top.isSame(shown) && Animations.areEnabled()) {
            before = shown;
            forward = top.position() > shown.position();
            turning = now;
        }
        shown = top;
    }

    boolean isThere() { return there; }
    boolean isOpen() { return open; }
    boolean isTurning() { return before != null; }
    boolean isForward() { return forward; }
    Sheet getShown() { return shown; }
    double getSlide() { return slide.getValue(); }

    void toggle() {
        open = there && width == 0 && !open;
        before = null;
    }

    void close() {
        open = false;
        before = null;
    }

    boolean onCorner(double x, double y) {
        return there && width == 0 && corner().contains(x, y);
    }

    private Area corner() {
        return new Area(left ? -BookPlace.CORNER - 2 : BookLayout.WIDTH, 10, BookPlace.CORNER + 2, 46);
    }

    /** Whether the mouse is above a sheet, nothing below it reacts then. */
    boolean covers(double x, double y) {
        if (!there) return false;
        if (width > 0) {
            double away = left ? -x : x - BookLayout.WIDTH;
            return away >= 0 && away < width + 2 * STEP && y >= TOP && y < TOP + height() + 2 * STEP;
        }
        Area lying = open();
        return open && x >= lying.x() - 2 && x < lying.x() + lying.w() + 2 && y >= lying.y() - 2 && y < lying.y() + lying.h() + 2;
    }

    /** What gets input at the moment. */
    List<BookWidget> widgets() {
        return isReady() && (open || width > 0) ? List.of(shown.content()) : List.of();
    }

    private boolean isReady() {
        return there && before == null && (open || slide.isResting());
    }

    /** The part for everything that is written on a sheet. */
    Area getPaper() {
        return width > 0 ? new Area((left ? -width : BookLayout.WIDTH) + 9, TOP + 12, width - 18, height() - 22) : new Area(open().x() + 11, TOP + 12, open().w() - 22, height() - 22);
    }

    // Drawing

    private float round(double value) {
        return Math.round(value * pixel) / pixel;
    }

    /** What looks out from behind the book. Has to be drawn before it.
     *  @param still a pen without a mouse, for sheets that move */
    void drawBehind(Pen pen, Pen still, float delta) {
        if (shown == null || slide.getValue() <= 0) return;
        if (width == 0) {
            drawCorner(pen);
            return;
        }
        Area sheet = new Area(left ? -width : BookLayout.WIDTH - HIDDEN, TOP, width + HIDDEN, height());
        float moved = side() * round((slide.getValue() - 1) * (width + 12));
        draw(isReady() ? pen : still, sheet, moved, delta);
    }

    void drawOpen(Pen pen, Pen still, float delta) {
        if (open) draw(isReady() ? pen : still, open(), 0, delta);
    }

    /** Where away from the book is. */
    private int side() {
        return left ? -1 : 1;
    }

    private void drawCorner(Pen pen) {
        var g = pen.getGraphics();
        g.pose().pushMatrix();
        g.pose().translate(side() * round((slide.getValue() - 1) * 24), 0);
        Area corner = new Area(left ? 2 - BookPlace.CORNER : BookLayout.WIDTH - 12, TOP, 12 + BookPlace.CORNER - 2, 40);
        pen.getSkin().noteShadow(g, corner.x(), corner.y(), corner.w(), corner.h());
        pen.getSkin().sheet(g, corner.x(), corner.y(), corner.w(), corner.h(), 0);
        var colors = pen.getColors();
        int color = onCorner(pen.getMouseX(), pen.getMouseY()) ? colors.text() : colors.heading();
        int x = left ? 1 - BookPlace.CORNER : BookLayout.WIDTH;
        if (open) pen.icon(BookIcon.CROSS, x + 3, TOP + 17, color);
        else pen.text("?", x + 4, TOP + 16, color, colors.shadow());
        g.pose().popMatrix();
    }

    private void draw(Pen pen, Area sheet, float x, float delta) {
        if (before == null) {
            drawPile(pen, shown, sheet, count(shown.left()), 0, Integer.MAX_VALUE, x, true, delta);
            return;
        }
        double turned = BookClock.ease((BookClock.millis.getAsLong() - turning) / TURN);
        Sheet top = forward ? before : shown;
        Sheet below = forward ? shown : before;
        int above = count(top.left());
        int rest = count(below.left());
        double gone = forward ? turned : 1 - turned;
        if (open) drawRolled(pen, sheet, top, below, above, rest, gone, delta);
        else drawSliding(pen, sheet, top, below, above, rest, gone, x, delta);
    }

    /** The upper sheets move behind the book, the others take their place. */
    private void drawSliding(Pen pen, Area sheet, Sheet top, Sheet below, int above, int rest, double gone, float x, float delta) {
        // If several disappear at once, they move together.
        int moving = Math.max(1, above - rest);
        double limit = STEP * (above - 1) + STEP * (rest - above) * gone;
        drawPile(pen, below, sheet, rest, STEP * moving * (1 - gone), Math.max(limit, STEP * (rest - 1) * gone), x, true, delta);
        float moved = side() * round(-(width + 18) * gone);
        var g = pen.getGraphics();
        int last = STEP * (moving - 1);
        g.pose().pushMatrix();
        g.pose().translate(x + moved, 0);
        for (int i = 0; i < Math.min(3, Math.abs(moved)); i++) {
            int from = left ? sheet.x() - last - 3 + i : sheet.x() + sheet.w() + last;
            g.fill(from, sheet.y() + last + 1, from + 3 - i, sheet.y() + sheet.h() + last - 1, 0x17000000);
        }
        g.pose().popMatrix();
        drawPile(pen, top, sheet, moving, 0, Integer.MAX_VALUE, x + moved, false, delta);
    }

    /** There is no book to disappear behind, so the upper sheet rolls up. */
    private void drawRolled(Pen pen, Area sheet, Sheet top, Sheet below, int above, int rest, double gone, float delta) {
        drawPile(pen, below, sheet, rest, 0, Math.max(0, STEP * (above - 1) + STEP * (rest - above) * gone), 0, true, delta);
        var g = pen.getGraphics();
        int bottom = sheet.y() + sheet.h();
        int at = (int) Math.round(sheet.y() - 5 + (sheet.h() + 5) * (1 - gone));
        if (at > sheet.y()) pen.clip(new Area(sheet.x(), sheet.y(), sheet.w(), at - sheet.y()), () -> drawSheet(pen, top, sheet, 0, 0, false, delta));
        float size = Math.clamp((bottom - 6 - at) / 16f, 0, 1);
        if (size == 0) return;
        pen.clip(new Area(sheet.x(), sheet.y() + 1, sheet.w(), sheet.h() - 6), () -> {
            g.pose().pushMatrix();
            g.pose().translate(0, at - 3 * size);
            g.pose().scale(1, size);
            pen.getSkin().roll(g, sheet.x(), 0, sheet.w());
            g.pose().popMatrix();
        });
    }

    /**
     * @param shift how much further the sheets are than usual
     * @param limit how far away the lowest one may be
     */
    private void drawPile(Pen pen, Sheet top, Area sheet, int count, double shift, double limit, float x, boolean shadow, float delta) {
        var g = pen.getGraphics();
        for (int i = count - 1; i >= 0; i--) {
            float away = round(Math.min(STEP * i + shift, limit));
            if (i == 0) {
                drawSheet(pen, top, sheet, x + across(away), away, shadow && count == 1, delta);
                continue;
            }
            g.pose().pushMatrix();
            g.pose().translate(x + across(away), away);
            if (shadow && i == count - 1) pen.getSkin().noteShadow(g, sheet.x(), sheet.y(), sheet.w(), sheet.h());
            pen.getSkin().sheet(g, sheet.x(), sheet.y(), sheet.w(), sheet.h(), top.position() + i);
            g.pose().popMatrix();
        }
    }

    /** Next to the book the lower sheets are further away from it, on the page they are at the right. */
    private float across(float away) {
        return width > 0 ? side() * away : away;
    }

    private void drawSheet(Pen pen, Sheet top, Area sheet, float x, float y, boolean shadow, float delta) {
        var g = pen.getGraphics();
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        if (shadow) pen.getSkin().noteShadow(g, sheet.x(), sheet.y(), sheet.w(), sheet.h());
        pen.getSkin().sheet(g, sheet.x(), sheet.y(), sheet.w(), sheet.h(), top.position());
        drawContent(pen, top, delta);
        g.pose().popMatrix();
    }

    private void drawContent(Pen pen, Sheet sheet, float delta) {
        Area paper = getPaper();
        var title = sheet.title().get();
        int y = paper.y();
        if (title != null) {
            var colors = pen.getColors();
            for (String line : TextLayout.wrap(title.getString(), paper.w(), pen::measure)) {
                pen.marked(line, paper.x(), y, colors.heading(), colors.shadow(), sheet.query().get());
                y += LINE;
            }
            pen.line(paper.x(), y, paper.w(), colors.line());
            y += 6;
        }
        Area rest = new Area(paper.x(), y, paper.w(), Math.max(0, paper.y() + paper.h() - y));
        BookWidget content = sheet.content();
        // Its size is only known after the title. Nothing on it is hurt by getting the same place again.
        if (!content.getArea().equals(rest)) content.setArea(rest);
        if (content.isVisible()) content.draw(pen, delta);
    }
}
