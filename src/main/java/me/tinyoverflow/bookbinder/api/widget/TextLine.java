package me.tinyoverflow.bookbinder.api.widget;

import java.util.List;
import java.util.function.Supplier;
import me.tinyoverflow.bookbinder.api.Area;
import me.tinyoverflow.bookbinder.api.Pen;
import me.tinyoverflow.bookbinder.api.SearchQuery;
import me.tinyoverflow.bookbinder.api.TextLayout;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/** A text in one line. If it is too long, it is shortened and the tooltip shows all of it. */
public final class TextLine extends BookWidget {
    private final Supplier<Component> text;
    private TextStyle style = TextStyle.NORMAL;
    private Align align = Align.START;
    private Supplier<SearchQuery> query = () -> SearchQuery.EMPTY;

    public TextLine(Component text) {
        this(() -> text);
    }

    /** With a text that can change. */
    public TextLine(Supplier<Component> text) {
        super(new Area(0, 0, 0, 9));
        this.text = text;
    }

    public TextLine setStyle(TextStyle style) {
        this.style = style;
        return this;
    }

    /** Only matters if it is wider than its text. */
    public TextLine setAlign(Align align) {
        this.align = align;
        return this;
    }

    /** Highlights what was searched for. */
    public TextLine setQuery(Supplier<SearchQuery> query) {
        this.query = query;
        return this;
    }

    @Override
    public int getContentWidth() {
        return Minecraft.getInstance().font.width(text.get().getString());
    }

    @Override
    public int getMinWidth() { return 10; }

    @Override
    public void draw(Pen pen, float delta) {
        Area area = getArea();
        var colors = pen.getSkin().getPage();
        String full = text.get().getString();
        String fitted = TextLayout.fit(full, area.w(), pen::measure);
        pen.marked(fitted, area.x() + align.offset(area.w(), pen.measure(fitted)), area.y() + 1 + (area.h() - 9) / 2, style.color(colors), colors.shadow(), query.get());
        if (!fitted.equals(full) && pen.hovers(area)) pen.setTooltip(List.of(text.get()));
    }
}
