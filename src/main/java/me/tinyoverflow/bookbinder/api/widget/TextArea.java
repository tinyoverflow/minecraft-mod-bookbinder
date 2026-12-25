package me.tinyoverflow.bookbinder.api.widget;

import java.util.function.Consumer;
import java.util.function.Supplier;
import me.tinyoverflow.bookbinder.api.Area;
import me.tinyoverflow.bookbinder.api.BookColor;
import me.tinyoverflow.bookbinder.api.BookField;
import me.tinyoverflow.bookbinder.api.Pen;
import me.tinyoverflow.bookbinder.api.ScrollArea;
import me.tinyoverflow.bookbinder.api.SkinColors;
import me.tinyoverflow.bookbinder.api.TextLayout;
import me.tinyoverflow.bookbinder.internal.AreaBox;
import net.minecraft.network.chat.Component;

/**
 * Text with several lines, written directly on the paper. It grows with the text up to a limit and scrolls after that.
 * With {@link Length#FILL} as height it takes the space that is left.
 */
public final class TextArea extends BookWidget {
    private static final int VERTICAL = 4;
    private static final int LEFT = 5;
    private static final int RIGHT = 11;
    /** Share of the longest text from which on the player sees how much is left. */
    private static final double SHOWS_LIMIT = .8;

    private final AreaBox box;
    private final ScrollArea scroll = new ScrollArea(new Area(0, 0, 0, 0), -6);
    private final Supplier<String> value;
    private Supplier<Component> hint;
    private int minLines = 3;
    private int maxLines = 6;
    private int maxLength;
    private String last = "";

    /** @param name for the narrator, also shown while it is empty
     *  @param change called with every letter */
    public TextArea(Component name, Supplier<String> value, Consumer<String> change) {
        super(new Area(0, 0, 0, 0));
        this.value = value;
        hint = () -> name;
        box = new AreaBox(name, scroll, text -> {
            change.accept(text);
            last = read();
        }, this::load);
        setWidth(Length.FILL);
        load();
    }

    private String read() {
        String now = value.get();
        return now == null ? "" : now;
    }

    private void load() {
        last = read();
        if (!last.equals(box.getValue())) box.setValue(last);
    }

    /** Shown while it is empty. */
    public TextArea setHint(Supplier<Component> hint) {
        this.hint = hint;
        return this;
    }

    /** Without it there is no limit. */
    public TextArea setMaxLength(int maxLength) {
        this.maxLength = maxLength;
        box.setMaxLength(maxLength);
        load();
        return this;
    }

    /** Three to six lines if you do not change it. */
    public TextArea setLines(int min, int max) {
        if (min < 1 || max < min) throw new IllegalArgumentException("Lines from " + min + " to " + max);
        minLines = min;
        maxLines = max;
        return this;
    }

    @Override
    public int getContentWidth() { return 100; }

    @Override
    public int getMinWidth() { return 40; }

    @Override
    public int getContentHeight(int width) {
        return Math.clamp(box.countLines(textWidth(width)), minLines, maxLines) * AreaBox.LINE + 2 * VERTICAL;
    }

    @Override
    public int getMinHeight(int width) { return minLines * AreaBox.LINE + 2 * VERTICAL; }

    private static int textWidth(int width) {
        return Math.max(1, width - LEFT - RIGHT);
    }

    private void place() {
        Area area = getArea();
        scroll.setView(new Area(area.x() + 1, area.y() + VERTICAL, area.w() - 2, area.h() - 2 * VERTICAL));
        box.place(new Area(area.x() + LEFT, area.y() + VERTICAL, textWidth(area.w()), area.h() - 2 * VERTICAL));
    }

    @Override
    public void draw(Pen pen, float delta) {
        if (!read().equals(last)) load();
        place();
        Area area = getArea();
        SkinColors colors = pen.getSkin().getPage();
        boolean focused = box.isFocused();
        if (focused) frame(pen, pen.getSkin().getColor(BookColor.GOLD));
        else if (pen.hovers(area)) frame(pen, colors.line() & 0xffffff | (colors.line() >>> 24) / 2 << 24);
        if (box.getValue().isEmpty() && !focused) {
            pen.text(TextLayout.fit(hint.get().getString(), area.w() - LEFT - RIGHT, pen::measure), area.x() + LEFT, area.y() + VERTICAL + 1, colors.muted(), colors.shadow());
        }
        scroll.draw(pen, () -> box.draw(pen, colors.text(), colors.shadow()));
        int length = box.getValue().length();
        if (focused && maxLength > 0 && length > maxLength * SHOWS_LIMIT) drawLimit(pen, length);
    }

    private void frame(Pen pen, int color) {
        Area area = getArea();
        var g = pen.getGraphics();
        int right = area.x() + area.w();
        int bottom = area.y() + area.h();
        g.fill(area.x(), area.y(), right, area.y() + 1, color);
        g.fill(area.x(), bottom - 1, right, bottom, color);
        g.fill(area.x(), area.y() + 1, area.x() + 1, bottom - 1, color);
        g.fill(right - 1, area.y() + 1, right, bottom - 1, color);
    }

    /** Interrupts the lower line of the frame. */
    private void drawLimit(Pen pen, int length) {
        Area area = getArea();
        String text = length + " / " + maxLength;
        int width = pen.measure(text);
        int right = area.x() + area.w() - 9;
        int y = area.y() + area.h() - 4;
        pen.getSkin().cover(pen.getGraphics(), right - width - 3, y, width + 6, 8, pen.getGround(), 1);
        pen.textRight(text, right, y, length >= maxLength ? pen.getSkin().getNo() : pen.getSkin().getPage().muted());
    }

    @Override
    public ScrollArea getScroll() {
        return scroll;
    }

    @Override
    public BookField getField() {
        place();
        Area area = getArea();
        // The scroll bar is not a part of the text.
        return new BookField(box, new Area(area.x(), area.y(), area.w() - (scroll.canScroll() ? 8 : 0), area.h()), () -> true, false);
    }
}
