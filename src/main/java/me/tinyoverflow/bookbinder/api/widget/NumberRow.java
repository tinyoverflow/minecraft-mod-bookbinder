package me.tinyoverflow.bookbinder.api.widget;

import java.util.function.IntConsumer;
import java.util.function.IntFunction;
import java.util.function.IntSupplier;
import me.tinyoverflow.bookbinder.api.Area;
import me.tinyoverflow.bookbinder.api.BookField;
import me.tinyoverflow.bookbinder.api.Pen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;

/** A number to type, with buttons for one step less or more. It counts when the player leaves the field or presses Enter. */
public final class NumberRow extends SettingRow {
    private final NumberField number;

    public NumberRow(Component title, NumberRange range, IntFunction<Component> format, IntSupplier value, IntConsumer change) {
        this(0, 0, title, range, format, value, change);
    }

    public NumberRow(int x, int y, Component title, NumberRange range, IntFunction<Component> format, IntSupplier value, IntConsumer change) {
        super(x, y, HEIGHT, title);
        number = new NumberField(title, range, format, value, change);
        setArea(getArea());
    }

    @Override
    public void setArea(Area area) {
        super.setArea(area);
        number.setArea(new Area(area.x() + area.w() - 68, area.y() + (area.h() - 12) / 2, 64, 13));
    }

    @Override
    protected int getRightWidth(int width) { return 71; }

    @Override
    public void draw(Pen pen, float delta) {
        drawTitle(pen, 7, 71);
        number.draw(pen, delta);
    }

    @Override
    public boolean click(double x, double y, boolean doubleClick) {
        return number.click(x, y, doubleClick);
    }

    @Override
    public boolean key(KeyEvent event) {
        return number.key(event);
    }

    @Override
    public BookField getField() {
        return number.getField();
    }
}
