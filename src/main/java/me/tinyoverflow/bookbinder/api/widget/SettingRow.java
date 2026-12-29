package me.tinyoverflow.bookbinder.api.widget;

import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;
import me.tinyoverflow.bookbinder.api.Area;
import me.tinyoverflow.bookbinder.api.Pen;
import me.tinyoverflow.bookbinder.api.SearchQuery;
import me.tinyoverflow.bookbinder.api.SkinColors;
import me.tinyoverflow.bookbinder.api.TextLayout;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/** A setting: the title on the left, the value on the right, quiet until the mouse is above it. */
public abstract class SettingRow extends BookWidget {
    public static final int WIDTH = 176;
    /** Without long texts. */
    public static final int HEIGHT = 20;
    private static final int LINE = 10;
    private static final int SIDE = 6;
    /** At least that much between the title and the value. */
    private static final int GAP = 6;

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

    /** The longest text this row can show as its value, so that it keeps its height when the value changes. Null if it is not a text. */
    protected String getLongestValue() { return null; }

    /** What is at the right edge next to the text of the value, or instead of it. */
    protected int getRightWidth(int width) { return 0; }

    /** @param title empty if everything fits next to each other */
    private record Wrapped(List<String> title, boolean below) {
        private static final Wrapped NONE = new Wrapped(List.of(), false);

        private int extra() { return title.isEmpty() ? 0 : (title.size() - (below ? 0 : 1)) * LINE; }
    }

    /** Nothing is shortened: long titles get more lines, and a value without enough space gets one below them. */
    private Wrapped wrap(int width) {
        var font = Minecraft.getInstance().font;
        String title = getTitle().getString();
        String value = getLongestValue();
        int space = width - 2 * SIDE - getRightWidth(width);
        if (font.width(title) + (value == null ? 0 : GAP + font.width(value)) <= space) return Wrapped.NONE;
        return new Wrapped(TextLayout.wrap(title, Math.max(space, 20), font::width), value != null);
    }

    /** Without the additional lines if something else has decided how high this is. */
    private Wrapped wrapped() {
        var wrapped = wrap(getArea().w());
        return getArea().h() < super.getContentHeight(getArea().w()) + wrapped.extra() ? Wrapped.NONE : wrapped;
    }

    @Override
    public int getContentHeight(int width) { return super.getContentHeight(width) + wrap(width).extra(); }

    /** How much higher it is than usual, because of a long title or value. */
    protected final int getExtraHeight() { return wrapped().extra(); }

    /** Draws the frame and the title. {@code valueWidth} is the space at the right that is needed for the value. */
    protected final void drawTitle(Pen pen, int y, int valueWidth) {
        Area area = getArea();
        if (isActive(pen) || highlighted.getAsBoolean()) pen.getSkin().selection(pen.getGraphics(), area.x(), area.y(), area.w(), area.h(), false);
        SkinColors colors = pen.getSkin().getPage();
        var lines = wrapped().title;
        for (int i = 0; i < lines.size(); i++) pen.marked(lines.get(i), area.x() + SIDE, area.y() + y + i * LINE, colors.text(), colors.shadow(), query);
        if (!lines.isEmpty()) return;
        String full = getTitle().getString();
        String fitted = TextLayout.fit(full, area.w() - valueWidth - 2 * SIDE, pen::measure);
        pen.marked(fitted, area.x() + SIDE, area.y() + y, colors.text(), colors.shadow(), query);
        if (!fitted.equals(full) && pen.hovers(area)) pen.setTooltip(List.of(getTitle()));
    }

    protected final int valueColor(Pen pen) {
        SkinColors colors = pen.getSkin().getPage();
        return isActive(pen) ? colors.text() : colors.muted();
    }

    private String fitValue(Pen pen, String value, int right) {
        int width = getArea().w();
        int beside = width - right - 2 * SIDE - pen.measure(getTitle().getString());
        return TextLayout.fit(value, wrapped().below ? width - right - SIDE : Math.max(beside, width / 2), pen::measure);
    }

    /** Space for {@link #drawTitle} that {@link #drawValue} will need. */
    protected final int valueWidth(Pen pen, String value, int right) {
        return pen.measure(fitValue(pen, value, right)) + right;
    }

    /** Draws a value that ends {@code right} before the right edge. */
    protected final void drawValue(Pen pen, String value, int right, int y) {
        String fitted = fitValue(pen, value, right);
        pen.marked(fitted, getArea().x() + getArea().w() - right - pen.measure(fitted) + 1, getArea().y() + y + getExtraHeight(), valueColor(pen), pen.getSkin().getPage().shadow(), query);
    }
}
