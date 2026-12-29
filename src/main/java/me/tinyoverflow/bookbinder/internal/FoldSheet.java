package me.tinyoverflow.bookbinder.internal;

import java.util.function.IntConsumer;
import java.util.function.IntFunction;
import java.util.function.IntSupplier;
import java.util.function.Supplier;
import me.tinyoverflow.bookbinder.api.Area;
import me.tinyoverflow.bookbinder.api.BookIcon;
import me.tinyoverflow.bookbinder.api.Pen;
import me.tinyoverflow.bookbinder.api.ScrollArea;
import me.tinyoverflow.bookbinder.api.SkinColors;
import me.tinyoverflow.bookbinder.api.TextLayout;
import me.tinyoverflow.bookbinder.api.widget.Align;
import me.tinyoverflow.bookbinder.api.widget.BookOverlay;
import net.minecraft.client.Minecraft;

/** A note that unfolds field by field. Every field is a choice, the chosen one has a symbol. */
public final class FoldSheet extends BookOverlay {
    private static final int FIELD = 20;
    private static final int HIGH_FIELD = 28;
    private static final int MAX_VISIBLE = 9;
    private static final int MAX_VISIBLE_HIGH = 6;
    private static final int MAX_WIDTH = 220;

    private final Supplier<Area> anchor;
    private final IntSupplier count;
    private final IntFunction<String> name;
    private final IntFunction<BookIcon> icon;
    private final IntConsumer choose;
    private final boolean stays;
    private ScrollArea scroll;
    private int peeked = -1;
    /** A second line for every field, null for none. */
    private IntFunction<String> line;
    private Align align = Align.END;

    /** @param anchor the sheet starts at its top right corner
     *  @param icon null for everything that is not chosen
     *  @param stays whether it stays open after a click */
    public FoldSheet(Supplier<Area> anchor, IntSupplier count, IntFunction<String> name, IntFunction<BookIcon> icon, IntConsumer choose, boolean stays) {
        this.anchor = anchor;
        this.count = count;
        this.name = name;
        this.icon = icon;
        this.choose = choose;
        this.stays = stays;
    }

    public FoldSheet setLine(IntFunction<String> line) {
        this.line = line;
        return this;
    }

    /** Which edge it has in common with its anchor. */
    public FoldSheet setAlign(Align align) {
        this.align = align;
        return this;
    }

    private int field() { return line == null ? FIELD : HIGH_FIELD; }
    private int maxVisible() { return line == null ? MAX_VISIBLE : MAX_VISIBLE_HIGH; }

    @Override
    protected void opened() {
        int fields = count.getAsInt();
        int longest = 0;
        for (int i = 0; i < fields; i++) {
            var font = Minecraft.getInstance().font;
            longest = Math.max(longest, Math.max(font.width(name.apply(i)), line == null ? 0 : font.width(line.apply(i))));
        }
        int width = Math.min(MAX_WIDTH, longest + 38 + (fields > maxVisible() ? 6 : 0));
        int height = Math.min(fields, maxVisible()) * field();
        Area from = anchor.get();
        int x = switch (align) {
            case START -> from.x();
            case CENTER -> from.x() + (from.w() - width) / 2;
            case END -> from.x() + from.w() - width;
        };
        setArea(BookLayout.keepInside(new Area(x, from.y(), width, height)));
        scroll = new ScrollArea(getArea(), getArea().x() + width - 6);
        scroll.setContent(fields * field());
        for (int i = 0; i < fields; i++) if (icon.apply(i) != null) scroll.setOffset((i - maxVisible() / 2) * field());
        peeked = -1;
    }

    /** The field below the mouse, otherwise -1. */
    public int getPeeked() {
        return isOpen() && peeked < count.getAsInt() ? peeked : -1;
    }

    @Override
    protected Area getSource() { return anchor.get(); }

    @Override
    public void draw(Pen pen, float delta) {
        Area area = getArea();
        double progress = getUnfolded();
        int visible = area.h() / field();
        peeked = -1;
        pen.getSkin().note(pen.getGraphics(), area.x(), area.y(), area.w(), Math.max(2, (int) Math.round(area.h() * progress)), 0);
        if (progress >= 1) {
            scroll.draw(pen, () -> {
                for (int i = scroll.getOffset() / field(); i < count.getAsInt() && i * field() < scroll.getOffset() + area.h() + 1; i++) {
                    drawField(pen, i, area.y() + i * field() - scroll.getOffset());
                }
            });
            return;
        }
        int first = scroll.getOffset() / field();
        var pose = pen.getGraphics().pose();
        for (int i = 0; i < visible; i++) {
            double open = Math.clamp(progress * visible - i, 0, 1);
            if (open <= 0) break;
            pose.pushMatrix();
            pose.translate(0, area.y() + i * field());
            pose.scale(1, (float) open);
            if (first + i < count.getAsInt()) drawField(pen, first + i, 0);
            pose.popMatrix();
        }
    }

    private void drawField(Pen pen, int index, int y) {
        Area area = getArea();
        SkinColors colors = pen.getSkin().getPage();
        var g = pen.getGraphics();
        int right = area.x() + area.w() - 1;
        if (index % 2 == 1) g.fill(area.x() + 1, y, right, y + field(), 0x0d46280a);
        if (index > 0) g.fill(area.x() + 1, y, right, y + 1, 0x1a000000);
        BookIcon chosen = icon.apply(index);
        boolean hovered = isOpen() && pen.hovers(new Area(area.x(), y, area.w(), field()));
        if (hovered) {
            peeked = index;
            g.fill(area.x() + 1, y, right, y + field(), pen.getSkin().getHover());
        }
        if (chosen != null) pen.icon(chosen, area.x() + 13 - chosen.getWidth() / 2, y + (field() - chosen.getHeight()) / 2, pen.getSkin().getYes());
        String text = TextLayout.fit(name.apply(index), area.w() - 30, pen::measure);
        pen.text(text, area.x() + 24, y + (line == null ? 7 : 5), line != null || hovered || chosen != null ? colors.text() : colors.muted(), colors.shadow());
        if (line != null) pen.text(TextLayout.fit(line.apply(index), area.w() - 30, pen::measure), area.x() + 24, y + 16, colors.muted(), colors.shadow());
    }

    @Override
    public boolean click(double x, double y, boolean doubleClick) {
        int index = (int) (y - getArea().y() + scroll.getOffset()) / field();
        if (index < 0 || index >= count.getAsInt()) return false;
        choose.accept(index);
        if (!stays) close();
        return true;
    }

    @Override
    public ScrollArea getScroll() {
        return scroll;
    }
}
