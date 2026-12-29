package me.tinyoverflow.bookbinder.api.widget;

import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import me.tinyoverflow.bookbinder.api.Area;
import me.tinyoverflow.bookbinder.api.Pen;
import me.tinyoverflow.bookbinder.internal.Hsv;
import net.minecraft.network.chat.Component;

/** A color as {@code 0xRRGGBB}. */
public final class ColorRow extends SettingRow {
    private final IntSupplier value;
    private final Popover popover;

    public ColorRow(Component title, IntSupplier value, IntConsumer change) {
        this(0, 0, title, value, change);
    }

    public ColorRow(int x, int y, Component title, IntSupplier value, IntConsumer change) {
        super(x, y, HEIGHT, title);
        this.value = value;
        popover = new Popover(new ColorPicker(title, value, change)).attachTo(this).setAlign(Align.END);
    }

    @Override
    protected String getLongestValue() { return Hsv.hex(value.getAsInt()); }

    @Override
    protected int getRightWidth(int width) { return 19; }

    @Override
    public void draw(Pen pen, float delta) {
        String code = Hsv.hex(value.getAsInt());
        drawTitle(pen, 7, valueWidth(pen, code, 25));
        drawValue(pen, code, 25, 7);
        Area area = getArea();
        int x = area.x() + area.w() - 20;
        int y = area.y() + 4 + getExtraHeight();
        var g = pen.getGraphics();
        g.fill(x, y, x + 14, y + 12, pen.getSkin().getOutline());
        g.fill(x + 1, y + 1, x + 13, y + 11, 0xff000000 | value.getAsInt());
        g.fill(x + 1, y + 1, x + 13, y + 2, 0x4cffffff);
        g.fill(x + 1, y + 10, x + 13, y + 11, 0x33000000);
    }

    @Override
    public boolean click(double x, double y, boolean doubleClick) {
        popover.open();
        return true;
    }

    @Override
    public BookOverlay getOverlay() {
        return popover;
    }
}
