package me.tinyoverflow.bookbinder.api.widget;

import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import me.tinyoverflow.bookbinder.api.Area;
import me.tinyoverflow.bookbinder.api.BookField;
import me.tinyoverflow.bookbinder.api.Pen;
import me.tinyoverflow.bookbinder.internal.FieldBox;
import me.tinyoverflow.bookbinder.internal.Hsv;
import net.minecraft.network.chat.Component;

/** A field for saturation and value, a strip for the hue and the code of the color, 118 x 98. {@link ColorRow} shows it on a note. */
public final class ColorPicker extends BookWidget {
    private static final int BLACK = 0xff2a160c;
    private static final int FINE = 4;
    private static final int HUES = 6;

    private enum Held { NOTHING, FIELD, STRIP }

    private final IntSupplier value;
    private final IntConsumer change;
    private final FieldBox box;
    /** Kept, because black and gray have no hue of their own. */
    private Hsv color = new Hsv(0, 0, 0);
    private boolean drawn;
    /** The areas move if the page scrolls, so this only says which one it is. */
    private Held held = Held.NOTHING;

    /** @param name for the narrator
     *  @param value as {@code 0xRRGGBB} */
    public ColorPicker(Component name, IntSupplier value, IntConsumer change) {
        super(new Area(0, 0, 118, 98));
        this.value = value;
        this.change = change;
        box = new FieldBox(name, 7);
        box.setResponder(text -> {
            if (box.isFocused()) Hsv.parse(text).ifPresent(this::set);
        });
        box.whenFocused(() -> {}, this::showCode);
        box.setSelectsAll();
    }

    private int now() {
        return value.getAsInt() & 0xffffff;
    }

    private void showCode() {
        box.setValue(Hsv.hex(now()));
        box.moveCursorToStart(false);
    }

    private void set(int rgb) {
        color = Hsv.of(rgb);
        if (rgb != now()) change.accept(rgb);
    }

    private Area field() { return new Area(getArea().x() + 1, getArea().y() + 1, 98, 74); }
    private Area strip() { return new Area(getArea().x() + 107, getArea().y() + 1, 10, 74); }
    private Area code() { return new Area(getArea().x(), getArea().y() + 82, 62, 16); }

    private static int opaque(Hsv color) {
        return 0xff000000 | color.rgb();
    }

    @Override
    public void draw(Pen pen, float delta) {
        // The value can change from outside, but the same color must not lose its hue.
        if (color.rgb() != now() || !drawn) {
            if (color.rgb() != now()) color = Hsv.of(now());
            if (!box.isFocused()) showCode();
            drawn = true;
        }
        var g = pen.getGraphics();
        int outline = pen.getSkin().getOutline();
        Area field = field();
        frame(pen, field, outline);
        // Finer than the pixels of the book, otherwise the steps between the colors are visible.
        g.pose().pushMatrix();
        g.pose().translate(field.x(), field.y());
        g.pose().scale(1f / FINE, 1);
        int columns = field.w() * FINE;
        for (int column = 0; column < columns; column++) {
            g.fillGradient(column, 0, column + 1, field.h(), opaque(new Hsv(color.hue(), column / (columns - 1.0), 1)), 0xff000000);
        }
        g.pose().popMatrix();
        Area strip = strip();
        frame(pen, strip, outline);
        // Between two of these six colors the hue changes evenly, so the graphics card can do the rest.
        g.pose().pushMatrix();
        g.pose().translate(strip.x(), strip.y());
        g.pose().scale(1, 1f / HUES);
        for (int i = 0; i < HUES; i++) {
            g.fillGradient(0, i * strip.h(), strip.w(), (i + 1) * strip.h(), opaque(new Hsv((double) i / HUES, 1, 1)), opaque(new Hsv((i + 1.0) / HUES % 1, 1, 1)));
        }
        g.pose().popMatrix();
        int x = field.x() + (int) Math.round(color.saturation() * (field.w() - 1));
        int y = field.y() + (int) Math.round((1 - color.value()) * (field.h() - 1));
        g.fill(x - 3, y - 3, x + 4, y + 4, BLACK);
        g.fill(x - 2, y - 2, x + 3, y + 3, -1);
        g.fill(x - 1, y - 1, x + 2, y + 2, opaque(color));
        y = strip.y() + (int) Math.round(color.hue() * (strip.h() - 1));
        g.fill(strip.x() - 3, y - 2, strip.x() + 13, y + 3, BLACK);
        g.fill(strip.x() - 2, y - 1, strip.x() + 12, y + 2, -1);
        g.fill(strip.x() - 1, y, strip.x() + 11, y + 1, opaque(new Hsv(color.hue(), 1, 1)));

        FieldBox.background(pen, code());
        getField();
        box.draw(pen, "", delta);
        Area sample = new Area(code().x() + 69, code().y() + 1, 48, 14);
        frame(pen, sample, outline);
        g.fill(sample.x(), sample.y(), sample.x() + sample.w(), sample.y() + sample.h(), opaque(color));
    }

    private static void frame(Pen pen, Area inside, int color) {
        pen.getGraphics().fill(inside.x() - 1, inside.y() - 1, inside.x() + inside.w() + 1, inside.y() + inside.h() + 1, color);
    }

    private static boolean isNear(Area area, double x, double y) {
        return new Area(area.x() - 3, area.y() - 3, area.w() + 6, area.h() + 6).contains(x, y);
    }

    @Override
    public boolean click(double x, double y, boolean doubleClick) {
        held = isNear(strip(), x, y) ? Held.STRIP : isNear(field(), x, y) ? Held.FIELD : Held.NOTHING;
        if (held == Held.NOTHING) return false;
        drag(x, y);
        return true;
    }

    @Override
    public void drag(double x, double y) {
        if (held == Held.NOTHING) return;
        Area area = held == Held.FIELD ? field() : strip();
        double across = Math.clamp((x - area.x()) / (area.w() - 1), 0, 1);
        double down = Math.clamp((y - area.y()) / (area.h() - 1), 0, 1);
        color = held == Held.FIELD ? new Hsv(color.hue(), across, 1 - down) : new Hsv(Math.min(.999, down), color.saturation(), color.value());
        if (color.rgb() != now()) change.accept(color.rgb());
        showCode();
    }

    @Override
    public void release() {
        held = Held.NOTHING;
    }

    @Override
    public BookField getField() {
        Area code = code();
        box.place(code.x() + 5, code.y() + 4, code.w() - 8);
        return new BookField(box, code, () -> true, false);
    }
}
