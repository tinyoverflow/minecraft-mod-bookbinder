package me.tinyoverflow.bookbinder.api.widget;

import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;
import me.tinyoverflow.bookbinder.api.Area;
import me.tinyoverflow.bookbinder.api.Pen;
import me.tinyoverflow.bookbinder.api.SearchQuery;
import me.tinyoverflow.bookbinder.api.SkinColors;
import me.tinyoverflow.bookbinder.api.TextLayout;
import net.minecraft.network.chat.Component;

/** A setting: the title on the left, the value on the right, quiet until the mouse is above it. */
public abstract class SettingRow extends BookWidget {
    public static final int WIDTH = 176;
    public static final int HEIGHT = 20;

    private Supplier<Component> title;
    private SearchQuery query = SearchQuery.EMPTY;
    private BooleanSupplier highlighted = () -> false;

    protected SettingRow(int x, int y, int height, Component title) {
        super(new Area(x, y, WIDTH, height));
        this.title = () -> title;
        setWidth(Length.FILL);
    }

    @Override
    public int getMinWidth() {
        return 60;
    }

    public final Component getTitle() {
        return title.get();
    }

    /** With a text that can change. */
    public final void setTitle(Supplier<Component> title) {
        this.title = title;
    }

    /** Keeps its frame without the mouse, for example while something else explains this setting. */
    public final void setHighlighted(BooleanSupplier highlighted) {
        this.highlighted = highlighted;
    }

    /** Highlights in the title and the value what was searched for. */
    public final void setQuery(SearchQuery query) {
        this.query = query;
    }

    /** Whether the player is using it at the moment. */
    protected boolean isActive(Pen pen) {
        return pen.hovers(getArea()) || getOverlay() != null && getOverlay().isOpen();
    }

    /** Draws the frame and the title. {@code valueWidth} is the space at the right that is needed for the value. */
    protected final void drawTitle(Pen pen, int y, int valueWidth) {
        Area area = getArea();
        if (isActive(pen) || highlighted.getAsBoolean()) pen.getSkin().selection(pen.getGraphics(), area.x(), area.y(), area.w(), area.h(), false);
        SkinColors colors = pen.getSkin().getPage();
        String full = getTitle().getString();
        String fitted = TextLayout.fit(full, area.w() - valueWidth - 12, pen::measure);
        pen.marked(fitted, area.x() + 6, area.y() + y, colors.text(), colors.shadow(), query);
        if (!fitted.equals(full) && pen.hovers(area)) pen.setTooltip(List.of(getTitle()));
    }

    protected final int valueColor(Pen pen) {
        SkinColors colors = pen.getSkin().getPage();
        return isActive(pen) ? colors.text() : colors.muted();
    }

    private String fitValue(Pen pen, String value) {
        return TextLayout.fit(value, getArea().w() / 2, pen::measure);
    }

    /** Space for {@link #drawTitle} that {@link #drawValue} will need. */
    protected final int valueWidth(Pen pen, String value, int right) {
        return pen.measure(fitValue(pen, value)) + right;
    }

    /** Draws a value that ends {@code right} before the right edge. */
    protected final void drawValue(Pen pen, String value, int right, int y) {
        String fitted = fitValue(pen, value);
        pen.marked(fitted, getArea().x() + getArea().w() - right - pen.measure(fitted) + 1, getArea().y() + y, valueColor(pen), pen.getSkin().getPage().shadow(), query);
    }
}
