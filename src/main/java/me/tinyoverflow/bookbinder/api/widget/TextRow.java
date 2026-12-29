package me.tinyoverflow.bookbinder.api.widget;

import java.util.function.Consumer;
import java.util.function.Supplier;
import me.tinyoverflow.bookbinder.api.Area;
import me.tinyoverflow.bookbinder.api.BookField;
import me.tinyoverflow.bookbinder.api.Pen;
import net.minecraft.network.chat.Component;

/** A setting that is a short text. */
public final class TextRow extends SettingRow {
    private static final int TITLE = 68;
    private static final int RIGHT = 6;

    private final TextInput input;

    /** @param change called with every letter */
    public TextRow(Component title, Supplier<String> value, Consumer<String> change) {
        super(0, 0, HEIGHT, title);
        input = new TextInput(title, value, change).setHint(Component::empty);
    }

    /** Shown while the field is empty. */
    public TextRow setHint(Supplier<Component> hint) {
        input.setHint(hint);
        return this;
    }

    public TextRow setMaxLength(int maxLength) {
        input.setMaxLength(maxLength);
        return this;
    }

    @Override
    public int getMinWidth() { return 100; }

    /** The title gets no less than it has on a whole page, the rest of a wide row is for the text. */
    private void place() {
        Area area = getArea();
        int title = Math.min(TITLE, area.w() / 2);
        input.setArea(new Area(area.x() + title, area.y() + (area.h() - 16) / 2 + 1, area.w() - title - RIGHT, 16));
    }

    @Override
    protected int getRightWidth(int width) { return width - Math.min(TITLE, width / 2); }

    @Override
    public void draw(Pen pen, float delta) {
        place();
        drawTitle(pen, 7, getArea().w() - Math.min(TITLE, getArea().w() / 2));
        input.draw(pen, delta);
    }

    /** A click on the title reaches the field as well. */
    @Override
    public BookField getField() {
        place();
        BookField field = input.getField();
        return new BookField(field.box(), getArea(), field.visible(), field.home());
    }
}
