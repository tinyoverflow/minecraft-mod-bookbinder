package me.tinyoverflow.bookbinder.api.widget;

import java.util.function.Supplier;
import me.tinyoverflow.bookbinder.api.Area;
import me.tinyoverflow.bookbinder.api.BookIcon;
import me.tinyoverflow.bookbinder.api.Pen;
import me.tinyoverflow.bookbinder.api.TextLayout;
import net.minecraft.network.chat.Component;

/** Fills an empty page or list, so it does not look broken. */
public final class EmptyHint extends BookWidget {
    private final Supplier<Component> title;
    private final Supplier<Component> text;

    public EmptyHint(Component title, Component text) {
        this(() -> title, () -> text);
    }

    /** With texts that can change. */
    public EmptyHint(Supplier<Component> title, Supplier<Component> text) {
        this(new Area(0, 0, 0, 50), title, text);
        setWidth(Length.FILL);
        setHeight(Length.FILL);
    }

    /** Centered in the area. */
    public EmptyHint(Area area, Component title, Component text) {
        this(area, () -> title, () -> text);
    }

    public EmptyHint(Area area, Supplier<Component> title, Supplier<Component> text) {
        super(area);
        this.title = title;
        this.text = text;
    }

    static EmptyHint nothingFound(Area area) {
        return new EmptyHint(area, Component.translatable("bookbinder.search.none"), Component.translatable("bookbinder.search.other"));
    }

    @Override
    public int getContentWidth() {
        int own = super.getContentWidth();
        return own > 0 ? own : 100;
    }

    @Override
    public int getMinWidth() { return 40; }

    @Override
    public void draw(Pen pen, float delta) {
        Area area = getArea();
        var colors = pen.getSkin().getPage();
        var lines = TextLayout.wrap(text.get().getString(), area.w() - 8, pen::measure);
        int center = area.x() + area.w() / 2;
        int y = area.y() + Math.max(0, (area.h() - 30 - lines.size() * 10) / 2);
        pen.icon(BookIcon.NOTHING, center - BookIcon.NOTHING.getWidth() / 2, y, colors.muted());
        pen.textCenter(TextLayout.fit(title.get().getString(), area.w(), pen::measure), center, y + 16, colors.heading(), colors.shadow());
        y += 28;
        for (String line : lines) {
            pen.textCenter(line, center, y, colors.muted(), colors.shadow());
            y += 10;
        }
    }
}
