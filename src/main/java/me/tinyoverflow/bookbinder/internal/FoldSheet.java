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
import me.tinyoverflow.bookbinder.api.widget.BookOverlay;
import net.minecraft.client.Minecraft;

/** A note that unfolds field by field. Every field is a choice, the chosen one has a symbol. */
public final class FoldSheet extends BookOverlay {
    private static final int FIELD = 20;
    private static final int MAX_VISIBLE = 9;
    private static final int MAX_WIDTH = 220;

    private final Supplier<Area> anchor;
    private final IntSupplier count;
    private final IntFunction<String> name;
    private final IntFunction<BookIcon> icon;
    private final IntConsumer choose;
    private final boolean stays;
    private ScrollArea scroll;
    private int peeked = -1;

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

    @Override
    protected void opened() {
        int fields = count.getAsInt();
        int longest = 0;
        for (int i = 0; i < fields; i++) longest = Math.max(longest, Minecraft.getInstance().font.width(name.apply(i)));
        int width = Math.min(MAX_WIDTH, longest + 38 + (fields > MAX_VISIBLE ? 6 : 0));
        int height = Math.min(fields, MAX_VISIBLE) * FIELD;
        Area from = anchor.get();
        setArea(BookLayout.keepInside(new Area(from.x() + from.w() - width, from.y(), width, height)));
        scroll = new ScrollArea(getArea(), getArea().x() + width - 6);
        scroll.setContent(fields * FIELD);
        for (int i = 0; i < fields; i++) if (icon.apply(i) != null) scroll.setOffset((i - MAX_VISIBLE / 2) * FIELD);
        peeked = -1;
    }

    /** The field below the mouse, otherwise -1. */
    public int getPeeked() {
        return isOpen() && peeked < count.getAsInt() ? peeked : -1;
    }

    @Override
    public void draw(Pen pen, float delta) {
        Area area = getArea();
        double progress = getProgress();
        int visible = area.h() / FIELD;
        peeked = -1;
        pen.getSkin().note(pen.getGraphics(), area.x(), area.y(), area.w(), Math.max(2, (int) Math.round(area.h() * progress)), 0);
        if (progress >= 1) {
            scroll.draw(pen, () -> {
                for (int i = scroll.getOffset() / FIELD; i < count.getAsInt() && i * FIELD < scroll.getOffset() + area.h() + 1; i++) {
                    drawField(pen, i, area.y() + i * FIELD - scroll.getOffset());
                }
            });
            return;
        }
        int first = scroll.getOffset() / FIELD;
        var pose = pen.getGraphics().pose();
        for (int i = 0; i < visible; i++) {
            double open = Math.clamp(progress * visible - i, 0, 1);
            if (open <= 0) break;
            pose.pushMatrix();
            pose.translate(0, area.y() + i * FIELD);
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
        if (index % 2 == 1) g.fill(area.x() + 1, y, right, y + FIELD, 0x0d46280a);
        if (index > 0) g.fill(area.x() + 1, y, right, y + 1, 0x1a000000);
        BookIcon chosen = icon.apply(index);
        boolean hovered = isOpen() && pen.hovers(new Area(area.x(), y, area.w(), FIELD));
        if (hovered) {
            peeked = index;
            g.fill(area.x() + 1, y, right, y + FIELD, pen.getSkin().getHover());
        }
        if (chosen != null) pen.icon(chosen, area.x() + 13 - chosen.getWidth() / 2, y + (FIELD - chosen.getHeight()) / 2, pen.getSkin().getYes());
        String text = TextLayout.fit(name.apply(index), area.w() - 30, pen::measure);
        pen.text(text, area.x() + 24, y + 7, hovered || chosen != null ? colors.text() : colors.muted(), colors.shadow());
    }

    @Override
    public boolean click(double x, double y, boolean doubleClick) {
        int index = (int) (y - getArea().y() + scroll.getOffset()) / FIELD;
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
