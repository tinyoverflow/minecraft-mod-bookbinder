package me.tinyoverflow.bookbinder.api.widget;

import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.IntConsumer;
import java.util.function.IntFunction;
import java.util.function.IntSupplier;
import java.util.function.Supplier;
import me.tinyoverflow.bookbinder.api.Area;
import me.tinyoverflow.bookbinder.api.BookField;
import me.tinyoverflow.bookbinder.api.BookIcon;
import me.tinyoverflow.bookbinder.api.Ink;
import me.tinyoverflow.bookbinder.api.Pen;
import me.tinyoverflow.bookbinder.api.TextLayout;
import me.tinyoverflow.bookbinder.internal.FieldBox;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;

/** A number to type between two small buttons, without a title. It counts when the player leaves the field or presses Enter. 13 high. */
public final class NumberField extends BookWidget {
    private static final int BUTTON = 13;
    private static final int GAP = 2;

    private final NumberRange range;
    private final IntFunction<Component> format;
    private final IntSupplier value;
    private final IntConsumer change;
    private final FieldBox box;
    private IntSupplier bigStep = () -> 0;
    private Supplier<Component> stepTooltip;
    private BooleanSupplier enabled = () -> true;
    private String loaded = "";

    /** @param name for the narrator */
    public NumberField(Component name, NumberRange range, IntSupplier value, IntConsumer change) {
        this(name, range, number -> Component.literal(String.valueOf(number)), value, change);
    }

    /** @param format how the number is shown while nobody types */
    public NumberField(Component name, NumberRange range, IntFunction<Component> format, IntSupplier value, IntConsumer change) {
        super(new Area(0, 0, 64, BUTTON));
        this.range = range;
        this.format = format;
        this.value = value;
        this.change = change;
        box = new FieldBox(name, 11);
        box.whenFocused(this::load, this::store);
        box.setSelectsAll();
    }

    /** With the shift key, the buttons do this many instead of one step. The tooltip should say that. */
    public NumberField setBigStep(int bigStep, Supplier<Component> tooltip) {
        return setBigStep(() -> bigStep, tooltip);
    }

    /** With a step that can change. */
    public NumberField setBigStep(IntSupplier bigStep, Supplier<Component> tooltip) {
        this.bigStep = bigStep;
        stepTooltip = tooltip;
        return this;
    }

    public NumberField setEnabled(BooleanSupplier enabled) {
        this.enabled = enabled;
        return this;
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

    private int step() {
        return bigStep.getAsInt() > 0 && Minecraft.getInstance().hasShiftDown() ? bigStep.getAsInt() : range.step();
    }

    private Area less() { return new Area(getArea().x(), getArea().y(), BUTTON, BUTTON); }
    private Area number() { return new Area(getArea().x() + BUTTON + GAP, getArea().y(), getArea().w() - 2 * (BUTTON + GAP), BUTTON); }
    private Area more() { return new Area(getArea().x() + getArea().w() - BUTTON, getArea().y(), BUTTON, BUTTON); }

    @Override
    public int getMinWidth() { return 50; }

    @Override
    public void draw(Pen pen, float delta) {
        boolean usable = enabled.getAsBoolean();
        pen.button(less(), BookIcon.MINUS, usable && value.getAsInt() > range.min());
        pen.button(more(), BookIcon.PLUS, usable && value.getAsInt() < range.max());
        if (usable && stepTooltip != null && (pen.hovers(less()) || pen.hovers(more()))) pen.setTooltip(List.of(stepTooltip.get()));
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
        if (!enabled.getAsBoolean()) return false;
        int before = value.getAsInt();
        if (less().contains(x, y) && before > range.min()) set((long) before - step());
        else if (more().contains(x, y) && before < range.max()) set((long) before + step());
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
        return new BookField(box, field, enabled, false);
    }
}
