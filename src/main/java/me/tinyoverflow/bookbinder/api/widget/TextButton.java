package me.tinyoverflow.bookbinder.api.widget;

import java.util.function.BooleanSupplier;
import java.util.function.Supplier;
import me.tinyoverflow.bookbinder.api.Area;
import me.tinyoverflow.bookbinder.api.ButtonStyle;
import me.tinyoverflow.bookbinder.api.Pen;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/** A button with a text, best 17 high. */
public final class TextButton extends BookWidget {
    private final Supplier<Component> label;
    private final ButtonStyle style;
    private final Runnable click;
    private Popover popover;
    private BooleanSupplier enabled = () -> true;

    public TextButton(Component label, ButtonStyle style, Runnable click) {
        this(new Area(0, 0, 0, 17), label, style, click);
    }

    public TextButton(Supplier<Component> label, ButtonStyle style, Runnable click) {
        this(new Area(0, 0, 0, 17), label, style, click);
    }

    public TextButton(Area area, Component label, ButtonStyle style, Runnable click) {
        this(area, () -> label, style, click);
    }

    /** With a text that can change. */
    public TextButton(Area area, Supplier<Component> label, ButtonStyle style, Runnable click) {
        super(area);
        this.label = label;
        this.style = style;
        this.click = click;
    }

    /** Opens something below it. */
    public TextButton(Supplier<Component> label, ButtonStyle style, Popover popover) {
        this(label, style, popover::open);
        this.popover = popover.attachTo(this);
    }

    public TextButton(Component label, ButtonStyle style, Popover popover) {
        this(() -> label, style, popover);
    }

    public TextButton setEnabled(BooleanSupplier enabled) {
        this.enabled = enabled;
        return this;
    }

    @Override
    public int getContentWidth() {
        int own = super.getContentWidth();
        return own > 0 ? own : Minecraft.getInstance().font.width(label.get().getString()) + 20;
    }

    @Override
    public void draw(Pen pen, float delta) {
        pen.button(getArea(), label.get().getString(), style, enabled.getAsBoolean());
    }

    @Override
    public boolean click(double x, double y, boolean doubleClick) {
        if (!enabled.getAsBoolean()) return false;
        click.run();
        return true;
    }

    @Override
    public BookOverlay getOverlay() {
        return popover;
    }
}
