package me.tinyoverflow.bookbinder.api.widget;

import java.util.Comparator;
import java.util.function.IntConsumer;
import java.util.function.IntFunction;
import java.util.function.IntSupplier;
import java.util.function.Supplier;
import java.util.stream.IntStream;
import me.tinyoverflow.bookbinder.api.Area;
import me.tinyoverflow.bookbinder.api.Pen;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/** A number that is dragged. Higher than other rows, so the slider is as wide as the page. */
public final class SliderRow extends SettingRow {
    public static final int HEIGHT = 28;

    private final Supplier<NumberRange> range;
    private final IntFunction<Component> format;
    private final IntSupplier value;
    private final IntConsumer change;
    private boolean wheel;
    private boolean held;

    public SliderRow(Component title, NumberRange range, IntFunction<Component> format, IntSupplier value, IntConsumer change) {
        this(0, 0, title, range, format, value, change);
    }

    /** With a range that can change, for example because it belongs to something that the player selects. */
    public SliderRow(Component title, Supplier<NumberRange> range, IntFunction<Component> format, IntSupplier value, IntConsumer change) {
        this(0, 0, title, range, format, value, change);
    }

    public SliderRow(int x, int y, Component title, NumberRange range, IntFunction<Component> format, IntSupplier value, IntConsumer change) {
        this(x, y, title, () -> range, format, value, change);
    }

    private SliderRow(int x, int y, Component title, Supplier<NumberRange> range, IntFunction<Component> format, IntSupplier value, IntConsumer change) {
        super(x, y, HEIGHT, title);
        this.range = range;
        this.format = format;
        this.value = value;
        this.change = change;
    }

    /** The mouse wheel goes one step up or down. Not for rows in a list that scrolls, because the player would change them by accident. */
    public SliderRow setWheel() {
        wheel = true;
        return this;
    }

    @Override
    protected boolean isActive(Pen pen) {
        return held || super.isActive(pen);
    }

    /** One of both ends is the longest one. */
    @Override
    protected String getLongestValue() {
        var font = Minecraft.getInstance().font;
        var range = this.range.get();
        return IntStream.of(range.min(), range.max(), value.getAsInt()).mapToObj(it -> format.apply(it).getString()).max(Comparator.comparingInt(font::width)).orElseThrow();
    }

    @Override
    public void draw(Pen pen, float delta) {
        Area area = getArea();
        String text = format.apply(value.getAsInt()).getString();
        drawTitle(pen, 6, valueWidth(pen, text, 6));
        drawValue(pen, text, 6, 6);
        pen.getSkin().slider(pen.getGraphics(), area.x() + 6, area.y() + 16 + getExtraHeight(), area.w() - 12, range.get().share(value.getAsInt()), isActive(pen));
    }

    @Override
    public boolean click(double x, double y, boolean doubleClick) {
        held = true;
        drag(x, y);
        return true;
    }

    /** The middle of the handle follows the mouse. */
    @Override
    public void drag(double x, double y) {
        set(range.get().at((x - getArea().x() - 9.5) / (getArea().w() - 19)));
    }

    private void set(int next) {
        if (next != value.getAsInt()) change.accept(next);
    }

    @Override
    public boolean scroll(double x, double y, double amount) {
        if (!wheel) return false;
        var range = this.range.get();
        if (amount != 0) set(range.limit((long) value.getAsInt() + (amount > 0 ? range.step() : -range.step())));
        return true;
    }

    @Override
    public void release() {
        held = false;
    }
}
