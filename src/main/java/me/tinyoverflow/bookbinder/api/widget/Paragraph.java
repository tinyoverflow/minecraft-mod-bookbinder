package me.tinyoverflow.bookbinder.api.widget;

import java.util.List;
import java.util.function.Supplier;
import me.tinyoverflow.bookbinder.api.Area;
import me.tinyoverflow.bookbinder.api.Pen;
import me.tinyoverflow.bookbinder.api.SearchQuery;
import me.tinyoverflow.bookbinder.api.TextLayout;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/** A text with as many lines as it needs. */
public final class Paragraph extends BookWidget {
    private static final int LINE = 10;

    private final Supplier<Component> text;
    private TextStyle style = TextStyle.NORMAL;
    private Align align = Align.START;
    private Supplier<SearchQuery> query = () -> SearchQuery.EMPTY;
    private int maxLines = Integer.MAX_VALUE;
    private String wrapped;
    private int wrappedWidth = -1;
    private List<String> lines = List.of();

    public Paragraph(Component text) {
        this(() -> text);
    }

    /** With a text that can change. */
    public Paragraph(Supplier<Component> text) {
        super(new Area(0, 0, 0, 0));
        this.text = text;
        setWidth(Length.FILL);
    }

    public Paragraph setStyle(TextStyle style) {
        this.style = style;
        return this;
    }

    public Paragraph setAlign(Align align) {
        this.align = align;
        return this;
    }

    /** The last line is shortened if there would be more. */
    public Paragraph setMaxLines(int maxLines) {
        if (maxLines < 1) throw new IllegalArgumentException("Impossible number of lines: " + maxLines);
        this.maxLines = maxLines;
        wrapped = null;
        return this;
    }

    private List<String> lines(int width) {
        String now = text.get().getString();
        if (now.equals(wrapped) && width == wrappedWidth) return lines;
        wrapped = now;
        wrappedWidth = width;
        var font = Minecraft.getInstance().font;
        lines = TextLayout.wrap(now, width, font::width);
        if (lines.size() > maxLines) {
            String rest = String.join(" ", lines.subList(maxLines - 1, lines.size()));
            lines = java.util.stream.Stream.concat(lines.stream().limit(maxLines - 1), java.util.stream.Stream.of(TextLayout.fit(rest, width, font::width))).toList();
        }
        return lines;
    }

    /** Highlights what was searched for. */
    public Paragraph setQuery(Supplier<SearchQuery> query) {
        this.query = query;
        return this;
    }

    @Override
    public int getContentWidth() {
        return Minecraft.getInstance().font.width(text.get().getString());
    }

    @Override
    public int getMinWidth() { return 40; }

    @Override
    public int getContentHeight(int width) {
        return lines(width).size() * LINE;
    }

    @Override
    public void draw(Pen pen, float delta) {
        Area area = getArea();
        var colors = pen.getSkin().getPage();
        int y = area.y();
        for (String line : lines(area.w())) {
            pen.marked(line, area.x() + align.offset(area.w(), pen.measure(line)), y, style.color(colors), colors.shadow(), query.get());
            y += LINE;
        }
    }
}
