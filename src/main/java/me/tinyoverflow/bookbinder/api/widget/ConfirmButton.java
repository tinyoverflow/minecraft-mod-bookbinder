package me.tinyoverflow.bookbinder.api.widget;

import java.util.function.BooleanSupplier;
import me.tinyoverflow.bookbinder.api.Area;
import me.tinyoverflow.bookbinder.api.ButtonStyle;
import me.tinyoverflow.bookbinder.api.Pen;
import me.tinyoverflow.bookbinder.internal.ConfirmSheet;
import net.minecraft.network.chat.Component;

/** A button for something that cannot be undone. It asks first, and only a click on {@code confirm} runs the action. */
public final class ConfirmButton extends BookWidget {
    private final Component label;
    private final ConfirmSheet sheet;
    private BooleanSupplier enabled = () -> true;

    public ConfirmButton(Area area, Component label, Component question, Component explanation, Component confirm, Runnable action) {
        super(area);
        this.label = label;
        sheet = new ConfirmSheet(question, explanation, confirm, action);
    }

    public ConfirmButton setEnabled(BooleanSupplier enabled) {
        this.enabled = enabled;
        return this;
    }

    @Override
    public void draw(Pen pen, float delta) {
        pen.button(getArea(), label.getString(), ButtonStyle.PRIMARY, enabled.getAsBoolean());
    }

    @Override
    public boolean click(double x, double y, boolean doubleClick) {
        if (!enabled.getAsBoolean()) return false;
        sheet.open();
        return true;
    }

    @Override
    public BookOverlay getOverlay() {
        return sheet;
    }
}
