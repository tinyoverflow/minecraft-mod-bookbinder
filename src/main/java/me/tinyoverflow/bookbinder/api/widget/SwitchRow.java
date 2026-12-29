package me.tinyoverflow.bookbinder.api.widget;

import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import me.tinyoverflow.bookbinder.api.Area;
import me.tinyoverflow.bookbinder.api.BookIcon;
import me.tinyoverflow.bookbinder.api.Pen;
import net.minecraft.network.chat.Component;

/** On or off. */
public final class SwitchRow extends SettingRow {
    private final BooleanSupplier value;
    private final Consumer<Boolean> change;

    public SwitchRow(Component title, BooleanSupplier value, Consumer<Boolean> change) {
        this(0, 0, title, value, change);
    }

    public SwitchRow(int x, int y, Component title, BooleanSupplier value, Consumer<Boolean> change) {
        super(x, y, HEIGHT, title);
        this.value = value;
        this.change = change;
    }

    @Override
    protected int getRightWidth(int width) { return 18; }

    @Override
    public void draw(Pen pen, float delta) {
        drawTitle(pen, 7, 18);
        Area area = getArea();
        boolean on = value.getAsBoolean();
        int color = !isActive(pen) ? pen.getSkin().getPage().muted() : on ? pen.getSkin().getYes() : pen.getSkin().getNo();
        pen.icon(on ? BookIcon.CHECK : BookIcon.CROSS, area.x() + area.w() - (on ? 15 : 14), area.y() + 8 + getExtraHeight() / 2, color);
    }

    @Override
    public boolean click(double x, double y, boolean doubleClick) {
        change.accept(!value.getAsBoolean());
        return true;
    }
}
