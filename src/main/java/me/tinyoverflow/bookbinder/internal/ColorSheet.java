package me.tinyoverflow.bookbinder.internal;

import static me.tinyoverflow.bookbinder.internal.BookbinderClient.rgb;

import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import java.util.function.Supplier;
import me.tinyoverflow.bookbinder.api.Area;
import me.tinyoverflow.bookbinder.api.BookField;
import me.tinyoverflow.bookbinder.api.Pen;
import me.tinyoverflow.bookbinder.api.widget.BookOverlay;
import net.minecraft.network.chat.Component;

/** A note with a field for saturation and value, a strip for the hue and the code. */
public final class ColorSheet extends BookOverlay {
    private static final int WIDTH = 134;
    private static final int HEIGHT = 114;
    private static final int BLACK = 0xff2a160c;

    private final Supplier<Area> anchor;
    private final IntSupplier value;
    private final IntConsumer change;
    private final FieldBox box;
    /** Kept, because black and gray have no hue of their own. */
    private Hsv color = new Hsv(0, 0, 0);
    private Area held;

    public ColorSheet(Supplier<Area> anchor, Component name, IntSupplier value, IntConsumer change) {
        this.anchor = anchor;
        this.value = value;
        this.change = change;
        box = new FieldBox(name, 7);
        box.setResponder(text -> {
            if (box.isFocused()) Hsv.parse(text).ifPresent(this::set);
        });
        box.whenFocused(() -> {}, this::showCode);
        box.setSelectsAll();
    }

    @Override
    protected void opened() {
        Area from = anchor.get();
        setArea(BookLayout.keepInside(new Area(from.x() + from.w() - WIDTH, from.y() + from.h() + 2, WIDTH, HEIGHT)));
        held = null;
        color = Hsv.of(value.getAsInt() & 0xffffff);
        showCode();
    }

    private void showCode() {
        box.setValue(Hsv.hex(value.getAsInt()));
        box.moveCursorToStart(false);
    }

    private void set(int rgb) {
        color = Hsv.of(rgb);
        if (rgb != (value.getAsInt() & 0xffffff)) change.accept(rgb);
    }

    private Area field() { return new Area(getArea().x() + 9, getArea().y() + 9, 98, 74); }
    private Area strip() { return new Area(getArea().x() + 115, getArea().y() + 9, 10, 74); }
    private Area code() { return new Area(getArea().x() + 8, getArea().y() + 90, 62, 16); }

    @Override
    public void draw(Pen pen, float delta) {
        Area area = getArea();
        int height = (int) Math.round(area.h() * getProgress());
        if (height < 2) return;
        // The value can change from outside, but the same color must not lose its hue.
        if (color.rgb() != (value.getAsInt() & 0xffffff)) {
            color = Hsv.of(value.getAsInt() & 0xffffff);
            if (!box.isFocused()) showCode();
        }
        pen.getSkin().note(pen.getGraphics(), area.x(), area.y(), area.w(), height, 1);
        pen.clip(new Area(area.x(), area.y(), area.w(), height), () -> drawContent(pen, delta));
    }

    private void drawContent(Pen pen, float delta) {
        var g = pen.getGraphics();
        int outline = pen.getSkin().getOutline();
        Area field = field();
        frame(pen, field, outline);
        for (int column = 0; column < field.w(); column++) {
            int top = rgb(new Hsv(color.hue(), column / (field.w() - 1.0), 1).rgb());
            g.fillGradient(field.x() + column, field.y(), field.x() + column + 1, field.y() + field.h(), top, 0xff000000);
        }
        Area strip = strip();
        frame(pen, strip, outline);
        for (int row = 0; row < strip.h(); row++) {
            g.fill(strip.x(), strip.y() + row, strip.x() + strip.w(), strip.y() + row + 1, rgb(new Hsv((double) row / strip.h(), 1, 1).rgb()));
        }
        int x = field.x() + (int) Math.round(color.saturation() * (field.w() - 1));
        int y = field.y() + (int) Math.round((1 - color.value()) * (field.h() - 1));
        g.fill(x - 3, y - 3, x + 4, y + 4, BLACK);
        g.fill(x - 2, y - 2, x + 3, y + 3, -1);
        g.fill(x - 1, y - 1, x + 2, y + 2, rgb(color.rgb()));
        y = strip.y() + (int) Math.round(color.hue() * (strip.h() - 1));
        g.fill(strip.x() - 3, y - 2, strip.x() + 13, y + 3, BLACK);
        g.fill(strip.x() - 2, y - 1, strip.x() + 12, y + 2, -1);
        g.fill(strip.x() - 1, y, strip.x() + 11, y + 1, rgb(new Hsv(color.hue(), 1, 1).rgb()));

        FieldBox.background(pen, code());
        getField();
        box.draw(pen, "", delta);
        Area sample = new Area(code().x() + 69, code().y() + 1, 48, 14);
        frame(pen, sample, outline);
        g.fill(sample.x(), sample.y(), sample.x() + sample.w(), sample.y() + sample.h(), rgb(color.rgb()));
    }

    private static void frame(Pen pen, Area inside, int color) {
        pen.getGraphics().fill(inside.x() - 1, inside.y() - 1, inside.x() + inside.w() + 1, inside.y() + inside.h() + 1, color);
    }

    @Override
    public boolean click(double x, double y, boolean doubleClick) {
        held = null;
        for (Area area : new Area[] {field(), strip()}) {
            if (new Area(area.x() - 3, area.y() - 3, area.w() + 6, area.h() + 6).contains(x, y)) held = area;
        }
        if (held == null) return false;
        drag(x, y);
        return true;
    }

    @Override
    public void drag(double x, double y) {
        if (held == null) return;
        double across = Math.clamp((x - held.x()) / (held.w() - 1), 0, 1);
        double down = Math.clamp((y - held.y()) / (held.h() - 1), 0, 1);
        color = held.equals(field()) ? new Hsv(color.hue(), across, 1 - down) : new Hsv(Math.min(.999, down), color.saturation(), color.value());
        if (color.rgb() != (value.getAsInt() & 0xffffff)) change.accept(color.rgb());
        showCode();
    }

    @Override
    public void release() {
        held = null;
    }

    @Override
    public BookField getField() {
        Area code = code();
        box.place(code.x() + 5, code.y() + 4, code.w() - 8);
        return new BookField(box, code, () -> true, false);
    }
}
