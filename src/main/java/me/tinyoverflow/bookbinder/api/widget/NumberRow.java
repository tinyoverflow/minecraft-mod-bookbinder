package me.tinyoverflow.bookbinder.api.widget;

import java.util.function.IntConsumer;
import java.util.function.IntFunction;
import java.util.function.IntSupplier;
import me.tinyoverflow.bookbinder.api.Area;
import me.tinyoverflow.bookbinder.api.BookField;
import me.tinyoverflow.bookbinder.api.BookIcon;
import me.tinyoverflow.bookbinder.api.Ink;
import me.tinyoverflow.bookbinder.api.Pen;
import me.tinyoverflow.bookbinder.api.TextLayout;
import me.tinyoverflow.bookbinder.internal.FieldBox;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;

/** A number to type, with buttons for one step less or more. It counts when the player leaves the field or presses Enter. */
public final class NumberRow extends SettingRow {
    private final NumberRange range;
    private final IntFunction<Component> format;
    private final IntSupplier value;
    private final IntConsumer change;
    private final FieldBox box;
    private String loaded = "";

    public NumberRow(Component title, NumberRange range, IntFunction<Component> format, IntSupplier value, IntConsumer change) {
        this(0, 0, title, range, format, value, change);
    }

    public NumberRow(int x, int y, Component title, NumberRange range, IntFunction<Component> format, IntSupplier value, IntConsumer change) {
        super(x, y, HEIGHT, title);
        this.range = range;
        this.format = format;
        this.value = value;
        this.change = change;
        box = new FieldBox(title, 11);
        box.whenFocused(this::load, this::store);
        box.setSelectsAll();
    }

    private void load() {
        loaded = String.valueOf(value.getAsInt());
        box.setValue(loaded);
    }

    private void store() {
        // Only what the player typed, the value can be anything or change in the meantime.
        if (box.getValue().equals(loaded)) return;
        try {
            set(Long.parseLong(box.getValue().trim()));
        } catch (NumberFormatException e) {
            // Not a number, so the old one stays.
        }
    }

    private void set(long wanted) {
        int next = range.limit(wanted);
        if (next != value.getAsInt()) change.accept(next);
    }

    private Area less() { return part(68, 13); }
    private Area number() { return part(53, 34); }
    private Area more() { return part(17, 13); }

    private Area part(int fromRight, int width) {
        Area area = getArea();
        return new Area(area.x() + area.w() - fromRight, area.y() + 4, width, 13);
    }

    @Override
    public void draw(Pen pen, float delta) {
        drawTitle(pen, 7, 71);
        pen.button(less(), BookIcon.MINUS, value.getAsInt() > range.min());
        pen.button(more(), BookIcon.PLUS, value.getAsInt() < range.max());
        Area field = number();
        FieldBox.background(pen, field);
        if (box.isFocused()) {
            getField();
            box.draw(pen, "", delta);
        } else {
            Ink ink = pen.getSkin().getField();
            String text = TextLayout.fit(format.apply(value.getAsInt()).getString(), field.w() - 4, pen::measure);
            pen.textCenter(text, field.x() + field.w() / 2, field.y() + 3, ink.color(), ink.shadow());
        }
    }

    @Override
    public boolean click(double x, double y, boolean doubleClick) {
        int before = value.getAsInt();
        if (less().contains(x, y) && before > range.min()) set((long) before - range.step());
        else if (more().contains(x, y) && before < range.max()) set((long) before + range.step());
        else return false;
        return true;
    }

    @Override
    public boolean key(KeyEvent event) {
        if (!box.isFocused() || !event.isConfirmation()) return false;
        store();
        load();
        box.selectAll();
        return true;
    }

    @Override
    public BookField getField() {
        Area field = number();
        box.place(field.x() + 4, field.y() + 3, field.w() - 6);
        return new BookField(box, field, () -> true, false);
    }
}
