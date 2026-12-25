package me.tinyoverflow.bookbinder.api.widget;

import java.util.List;
import java.util.function.Supplier;
import me.tinyoverflow.bookbinder.api.Area;
import me.tinyoverflow.bookbinder.api.BookIcon;
import me.tinyoverflow.bookbinder.api.Pen;
import net.minecraft.network.chat.Component;

/** A symbol inside of a {@link TextInput} that can be clicked. */
public final class InputButton extends BookWidget {
    private final BookIcon icon;
    private final Supplier<Component> tooltip;
    private final Runnable click;
    private final BookOverlay overlay;
    private boolean removes;

    /** @param tooltip null for none */
    public InputButton(BookIcon icon, Supplier<Component> tooltip, Runnable click) {
        this(icon, tooltip, click, null);
    }

    /** Opens something. */
    public InputButton(BookIcon icon, Supplier<Component> tooltip, BookOverlay overlay) {
        this(icon, tooltip, overlay::open, overlay);
    }

    private InputButton(BookIcon icon, Supplier<Component> tooltip, Runnable click, BookOverlay overlay) {
        super(new Area(0, 0, icon.getWidth() < 7 ? 15 : 16, 16));
        this.icon = icon;
        this.tooltip = tooltip;
        this.click = click;
        this.overlay = overlay;
        if (overlay instanceof Popover popover) popover.attachTo(this);
    }

    /** Red below the mouse. */
    public InputButton setRemoves() {
        removes = true;
        return this;
    }

    @Override
    public void draw(Pen pen, float delta) {
        Area area = getArea();
        var skin = pen.getSkin();
        boolean hovered = pen.hovers(area);
        int color = hovered || overlay != null && overlay.isOpen() ? removes ? skin.getNo() : skin.getField().color() : skin.getFieldHint();
        pen.icon(icon, area.x() + (area.w() - icon.getWidth()) / 2, area.y() + (area.h() - icon.getHeight()) / 2, color);
        if (hovered && tooltip != null) pen.setTooltip(List.of(tooltip.get()));
    }

    @Override
    public boolean click(double x, double y, boolean doubleClick) {
        click.run();
        return true;
    }

    @Override
    public BookOverlay getOverlay() {
        return overlay;
    }
}
