package me.tinyoverflow.bookbinder.api.widget;

import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;
import me.tinyoverflow.bookbinder.api.Area;
import me.tinyoverflow.bookbinder.api.BookIcon;
import me.tinyoverflow.bookbinder.api.Pen;
import net.minecraft.network.chat.Component;

/** A small button with a symbol. The tooltip has to say what it does. */
public final class IconButton extends BookWidget {
    public static final int SIZE = 17;

    private final BookIcon icon;
    private final Supplier<Component> tooltip;
    private final Runnable click;
    private Popover popover;
    private BooleanSupplier enabled = () -> true;

    public IconButton(BookIcon icon, Component tooltip, Runnable click) {
        this(0, 0, icon, tooltip, click);
    }

    /** With a text that can change. */
    public IconButton(BookIcon icon, Supplier<Component> tooltip, Runnable click) {
        this(0, 0, icon, tooltip, click);
    }

    public IconButton(int x, int y, BookIcon icon, Component tooltip, Runnable click) {
        this(x, y, icon, () -> tooltip, click);
    }

    public IconButton(int x, int y, BookIcon icon, Supplier<Component> tooltip, Runnable click) {
        super(new Area(x, y, SIZE, SIZE));
        this.icon = icon;
        this.tooltip = tooltip;
        this.click = click;
    }

    /** Opens something below it. */
    public IconButton(BookIcon icon, Component tooltip, Popover popover) {
        this(icon, () -> tooltip, popover);
    }

    public IconButton(BookIcon icon, Supplier<Component> tooltip, Popover popover) {
        this(icon, tooltip, popover::open);
        this.popover = popover.attachTo(this);
    }

    public IconButton setEnabled(BooleanSupplier enabled) {
        this.enabled = enabled;
        return this;
    }

    @Override
    public void draw(Pen pen, float delta) {
        pen.button(getArea(), icon, enabled.getAsBoolean());
        if (pen.hovers(getArea())) pen.setTooltip(List.of(tooltip.get()));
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
