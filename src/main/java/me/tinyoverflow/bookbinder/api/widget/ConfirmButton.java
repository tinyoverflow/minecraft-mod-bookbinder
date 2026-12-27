package me.tinyoverflow.bookbinder.api.widget;

import java.util.function.BooleanSupplier;
import java.util.function.Supplier;
import me.tinyoverflow.bookbinder.api.Area;
import me.tinyoverflow.bookbinder.api.ButtonStyle;
import me.tinyoverflow.bookbinder.api.Pen;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

/** A button for something that cannot be undone. It asks first, and only a click on {@code confirm} runs the action. */
public final class ConfirmButton extends BookWidget {
    private static final int NOTE_WIDTH = 160;
    private static final int MAX_LINES = 14;

    private final Supplier<Component> label;
    private final Popover popover;
    private BooleanSupplier enabled = () -> true;
    private ButtonStyle style = ButtonStyle.PRIMARY;

    public ConfirmButton(Component label, Component question, Component explanation, Component confirm, Runnable action) {
        this(new Area(0, 0, 0, 17), label, question, explanation, confirm, action);
    }

    /** With texts that can change. */
    public ConfirmButton(Supplier<Component> label, Supplier<Component> question, Supplier<Component> explanation, Supplier<Component> confirm, Runnable action) {
        this(new Area(0, 0, 0, 17), label, question, explanation, confirm, action);
    }

    public ConfirmButton(Area area, Component label, Component question, Component explanation, Component confirm, Runnable action) {
        this(area, () -> label, () -> question, () -> explanation, () -> confirm, action);
    }

    public ConfirmButton(Area area, Supplier<Component> label, Supplier<Component> question, Supplier<Component> explanation, Supplier<Component> confirm, Runnable action) {
        super(area);
        this.label = label;
        popover = question(question, explanation, confirm, action);
    }

    /** Only the note that asks, for a widget of your own. */
    public static Popover question(Supplier<Component> question, Supplier<Component> explanation, Supplier<Component> confirm, Runnable action) {
        var popover = new Popover[1];
        return popover[0] = new Popover(new Column(8)
            .add(new TextLine(question).setStyle(TextStyle.HEADING).setAlign(Align.CENTER).setWidth(Length.FILL))
            .add(new Paragraph(explanation).setAlign(Align.CENTER).setMaxLines(MAX_LINES))
            .add(new Row(6)
                .add(button(popover, () -> CommonComponents.GUI_CANCEL, ButtonStyle.NORMAL, () -> {}))
                .add(button(popover, confirm, ButtonStyle.PRIMARY, action)))
            .setWidth(Length.fixed(NOTE_WIDTH))).setCentered().setPadding(10).setLook(3);
    }

    private static BookWidget button(Popover[] popover, Supplier<Component> label, ButtonStyle style, Runnable click) {
        return new TextButton(label, style, () -> {
            popover[0].close();
            click.run();
        }).setWidth(Length.FILL);
    }

    /** Primary if you do not change it. */
    public ConfirmButton setStyle(ButtonStyle style) {
        this.style = style;
        return this;
    }

    public ConfirmButton setEnabled(BooleanSupplier enabled) {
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
        popover.open();
        return true;
    }

    @Override
    public BookOverlay getOverlay() {
        return popover;
    }
}
