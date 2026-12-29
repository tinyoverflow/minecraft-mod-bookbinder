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
    private BookOverlay overlay;
    private boolean removes;
    private BooleanSupplier active = () -> false;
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
        overlay = popover.attachTo(this);
    }

    /** Opens anything, for example a {@link ChoiceSheet} or {@link ConfirmButton#question}. */
    public IconButton(BookIcon icon, Supplier<Component> tooltip, BookOverlay overlay) {
        this(icon, tooltip, overlay::open);
        this.overlay = overlay;
    }

    /** Lets the player choose files. */
    public IconButton(BookIcon icon, Supplier<Component> tooltip, FilePicker picker) {
        this(icon, tooltip, picker::open);
        overlay = picker.getOverlay();
    }

    /** Red, for something that deletes. */
    public IconButton setRemoves() {
        removes = true;
        return this;
    }

    /** Green while this is true, for something that is set or turned on. */
    public IconButton setActive(BooleanSupplier active) {
        this.active = active;
        return this;
    }

    public IconButton setEnabled(BooleanSupplier enabled) {
        this.enabled = enabled;
        return this;
    }

    @Override
    public void draw(Pen pen, float delta) {
        Area area = getArea();
        boolean usable = enabled.getAsBoolean();
        pen.button(area, icon, usable);
        if (usable && (removes || active.getAsBoolean()))
            pen.icon(icon, area.x() + (area.w() - icon.getWidth()) / 2, area.y() + (area.h() - icon.getHeight()) / 2, removes ? pen.getSkin().getNo() : pen.getSkin().getYes());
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
        return overlay;
    }
}
