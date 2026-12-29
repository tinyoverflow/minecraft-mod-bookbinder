package me.tinyoverflow.bookbinder.api.widget;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;
import me.tinyoverflow.bookbinder.api.BookIcon;
import me.tinyoverflow.bookbinder.api.Pen;
import me.tinyoverflow.bookbinder.internal.FoldSheet;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/** One of several values, chosen on a note that unfolds. */
public final class ChoiceRow<T> extends SettingRow {
    private final List<T> values;
    private final Function<T, Component> name;
    private final Supplier<T> value;
    private final FoldSheet sheet;

    public ChoiceRow(Component title, List<T> values, Function<T, Component> name, Supplier<T> value, Consumer<T> change) {
        this(0, 0, title, values, name, value, change);
    }

    public ChoiceRow(int x, int y, Component title, List<T> values, Function<T, Component> name, Supplier<T> value, Consumer<T> change) {
        super(x, y, HEIGHT, title);
        this.values = List.copyOf(values);
        this.name = name;
        this.value = value;
        sheet = new FoldSheet(this::getArea, this.values::size, i -> name.apply(this.values.get(i)).getString(),
            i -> Objects.equals(this.values.get(i), value.get()) ? BookIcon.CHECK : null, i -> change.accept(this.values.get(i)), false);
    }

    /** The value below the mouse while the note is open, for a preview. Otherwise null. */
    public T getPeeked() {
        return sheet.getPeeked() < 0 ? null : values.get(sheet.getPeeked());
    }

    @Override
    protected String getLongestValue() {
        var font = Minecraft.getInstance().font;
        return values.stream().map(it -> name.apply(it).getString()).max(Comparator.comparingInt(font::width)).orElse("");
    }

    @Override
    protected int getRightWidth(int width) { return 9; }

    @Override
    public void draw(Pen pen, float delta) {
        T current = value.get();
        String text = current == null ? "" : name.apply(current).getString();
        drawTitle(pen, 7, valueWidth(pen, text, 15));
        drawValue(pen, text, 15, 7);
        pen.icon(BookIcon.ARROW, getArea().x() + getArea().w() - 11, getArea().y() + 9 + getExtraHeight(), valueColor(pen));
    }

    @Override
    public boolean click(double x, double y, boolean doubleClick) {
        if (values.isEmpty()) return false;
        sheet.open();
        return true;
    }

    @Override
    public BookOverlay getOverlay() {
        return sheet;
    }
}
