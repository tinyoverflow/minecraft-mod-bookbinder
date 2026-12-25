package me.tinyoverflow.bookbinder.internal;

import me.tinyoverflow.bookbinder.api.Area;
import me.tinyoverflow.bookbinder.api.Ink;
import me.tinyoverflow.bookbinder.api.Pen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Text field of a widget. It tells the widget when it gets and loses the focus. */
public final class FieldBox extends EditBox {
    private Runnable entered = () -> {};
    private Runnable left = () -> {};
    private boolean selectsAll;
    /** Since the click that gave it the focus. */
    private boolean entering;
    private boolean marking = true;

    public FieldBox(Component name, int maxLength) {
        super(Minecraft.getInstance().font, 0, 0, 10, 10, name);
        setBordered(false);
        setMaxLength(maxLength);
    }

    public void whenFocused(Runnable entered, Runnable left) {
        this.entered = entered;
        this.left = left;
    }

    /** The first click marks everything, so that typing replaces it. */
    public void setSelectsAll() {
        selectsAll = true;
    }

    public void selectAll() {
        moveCursorToEnd(false);
        setHighlightPos(0);
    }

    @Override
    public void onClick(MouseButtonEvent event, boolean doubleClick) {
        marking = !entering;
        entering = false;
        if (marking) super.onClick(event, doubleClick);
        else selectAll();
    }

    /** A hand is never completely still, so moving a little must not undo the marking. */
    @Override
    protected void onDrag(MouseButtonEvent event, double dx, double dy) {
        if (marking) super.onDrag(event, dx, dy);
    }

    @Override
    public void setFocused(boolean focused) {
        boolean before = isFocused();
        super.setFocused(focused);
        if (focused && !before) {
            entered.run();
            entering = selectsAll;
            if (selectsAll) selectAll();
        }
        if (!focused && before) left.run();
    }

    public void place(int x, int y, int width) {
        setX(x);
        setY(y);
        setWidth(width);
    }

    /** The background is a separate step, because symbols can be between both. */
    public void draw(Pen pen, String hint, float delta) {
        Ink ink = pen.getSkin().getField();
        setTextColor(ink.color());
        setTextShadow(ink.shadow());
        if (getValue().isEmpty() && !hint.isEmpty()) pen.text(hint, getX() + (isFocused() ? 4 : 0), getY(), pen.getSkin().getFieldHint());
        extractRenderState(pen.getGraphics(), (int) pen.getMouseX(), (int) pen.getMouseY(), delta);
    }

    public static void background(Pen pen, Area area) {
        pen.getSkin().searchField(pen.getGraphics(), area.x(), area.y(), area.w(), area.h());
    }
}
