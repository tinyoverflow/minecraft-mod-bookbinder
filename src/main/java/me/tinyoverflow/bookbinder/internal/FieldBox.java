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
    /** The other end of the selection. Minecraft does not tell it. */
    private int highlight;
    private int maxLength;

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

    @Override
    public void setMaxLength(int maxLength) {
        super.setMaxLength(maxLength);
        this.maxLength = maxLength;
    }

    @Override
    public void setHighlightPos(int pos) {
        super.setHighlightPos(pos);
        highlight = Math.clamp(pos, 0, getValue().length());
    }

    public void place(int x, int y, int width) {
        setX(x);
        setY(y);
        if (width == getWidth()) return;
        setWidth(width);
        // Minecraft keeps the first visible letter, even if there is space for those before it now.
        int cursor = getCursorPosition();
        int end = highlight;
        setHighlightPos(0);
        setHighlightPos(end);
        setCursorPosition(cursor);
    }

    /** The background is a separate step, because symbols can be between both. */
    public void draw(Pen pen, String hint, float delta) {
        Ink ink = pen.getSkin().getField();
        setTextColor(ink.color());
        setTextShadow(ink.shadow());
        if (getValue().isEmpty() && !hint.isEmpty()) pen.text(hint, getX(), getY(), pen.getSkin().getFieldHint());
        // Minecraft shows an underscore at the end of a text, but only while there is space for more letters.
        int length = maxLength;
        super.setMaxLength(getValue().length());
        extractRenderState(pen.getGraphics(), (int) pen.getMouseX(), (int) pen.getMouseY(), delta);
        super.setMaxLength(length);
    }

    public static void background(Pen pen, Area area) {
        pen.getSkin().searchField(pen.getGraphics(), area.x(), area.y(), area.w(), area.h());
    }
}
