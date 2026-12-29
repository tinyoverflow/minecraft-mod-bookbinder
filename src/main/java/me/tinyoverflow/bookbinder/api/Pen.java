package me.tinyoverflow.bookbinder.api;

import java.util.List;
import me.tinyoverflow.bookbinder.internal.BookLayout;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

/** Draws one frame of the book. All sizes and the mouse are in book coordinates. */
public final class Pen {
    private static final int PARAGRAPH_WIDTH = 172;
    private static final int PARAGRAPH_LINES = 5;

    private final GuiGraphicsExtractor graphics;
    private final Font font;
    private final BookSkin skin;
    private final double mouseX;
    private final double mouseY;
    private List<Component> tooltip;
    private Area clip;
    private BookGround ground = BookGround.PAGE;

    public Pen(GuiGraphicsExtractor graphics, Font font, BookSkin skin, double mouseX, double mouseY) {
        this.graphics = graphics;
        this.font = font;
        this.skin = skin;
        this.mouseX = mouseX;
        this.mouseY = mouseY;
    }

    public GuiGraphicsExtractor getGraphics() { return graphics; }
    public Font getFont() { return font; }
    public BookSkin getSkin() { return skin; }
    public double getMouseX() { return mouseX; }
    public double getMouseY() { return mouseY; }

    /** The page, or the note while a {@link me.tinyoverflow.bookbinder.api.widget.BookOverlay} is drawn. */
    public BookGround getGround() { return ground; }
    public void setGround(BookGround ground) { this.ground = ground; }

    /** Colors for texts and lines on the current ground. */
    public SkinColors getColors() { return ground == BookGround.LIST ? skin.getList() : skin.getPage(); }

    /** The lines shown next to the mouse, or null. */
    public List<Component> getTooltip() { return tooltip; }
    public void setTooltip(List<Component> tooltip) { this.tooltip = tooltip; }

    /** Width of a text. */
    public int measure(String text) {
        return font.width(text);
    }

    public void text(String text, int x, int y, int color) {
        text(text, x, y, color, false);
    }

    public void text(String text, int x, int y, int color, boolean shadow) {
        graphics.text(font, text, x, y, color, shadow);
    }

    public void textRight(String text, int x, int y, int color) {
        textRight(text, x, y, color, false);
    }

    /** The text ends at {@code x}. */
    public void textRight(String text, int x, int y, int color, boolean shadow) {
        text(text, x - font.width(text) + 1, y, color, shadow);
    }

    public void textCenter(String text, int x, int y, int color) {
        textCenter(text, x, y, color, false);
    }

    public void textCenter(String text, int x, int y, int color, boolean shadow) {
        text(text, x - font.width(text) / 2, y, color, shadow);
    }

    public void line(int x, int y, int w, int color) {
        graphics.fill(x, y, x + w, y + 1, color);
    }

    /** Dotted line between a name and a number, as in a table of contents. */
    public void leader(int from, int to, int y) {
        for (int x = to; x >= from; x -= 3) graphics.fill(x, y, x + 1, y + 1, getColors().line());
    }

    /** Heading at the top of a page. */
    public void heading(String text, int center) {
        SkinColors colors = skin.getPage();
        textCenter(text, center, 13, colors.heading(), colors.shadow());
        line(center - 61, 23, 122, colors.line());
    }

    public void paragraph(String text, int x, int y, int color) {
        paragraph(text, x, y, color, PARAGRAPH_LINES);
    }

    /** Text as wide as a page. What does not fit into {@code maxLines} is shortened. */
    public void paragraph(String text, int x, int y, int color, int maxLines) {
        for (String line : TextLayout.wrap(text, PARAGRAPH_WIDTH, this::measure, maxLines)) {
            text(line, x, y, color, skin.getPage().shadow());
            y += 10;
        }
    }

    /** Always false for parts that are cut off by {@link #clip}. */
    public boolean hovers(Area area) {
        return (clip == null || clip.contains(mouseX, mouseY)) && area.contains(mouseX, mouseY);
    }

    /** Text whose searched parts are highlighted. */
    public void marked(String text, int x, int y, int color, boolean shadow, SearchQuery query) {
        for (var range : query.marks(text)) {
            int start = x + font.width(text.substring(0, range.start()));
            graphics.fill(start - 1, y - 1, start + font.width(text.substring(range.start(), range.end())), y + 9, skin.getMark());
        }
        text(text, x, y, color, shadow);
    }

    public void icon(BookIcon icon, int x, int y, int color) {
        for (int row = 0; row < icon.rows.length; row++) {
            String pixels = icon.rows[row];
            for (int start = pixels.indexOf('#'); start >= 0; ) {
                int end = start;
                while (end < pixels.length() && pixels.charAt(end) == '#') end++;
                graphics.fill(x + start, y + row, x + end, y + row + 1, color);
                start = pixels.indexOf('#', end);
            }
        }
    }

    /** Button with a symbol, best 17 x 17. */
    public void button(Area area, BookIcon icon, boolean enabled) {
        ButtonState state = !enabled ? ButtonState.DISABLED : hovers(area) ? ButtonState.HOVERED : ButtonState.NORMAL;
        skin.button(graphics, area.x(), area.y(), area.w(), area.h(), ButtonStyle.NORMAL, state);
        icon(icon, area.x() + (area.w() - icon.getWidth()) / 2, area.y() + (area.h() - icon.getHeight()) / 2, skin.label(ButtonStyle.NORMAL, state).color());
    }

    /** Small red label with a number or a word, 11 high. It ends at {@code right}. */
    public void badge(String text, int right, int y) {
        int w = font.width(text) + 7;
        int x = right - w;
        graphics.fill(x, y, right, y + 11, skin.getOutline());
        graphics.fill(x + 1, y + 1, right - 1, y + 10, 0xff96402a);
        graphics.fill(x + 1, y + 1, right - 1, y + 2, 0xffc0603f);
        graphics.fill(x + 1, y + 9, right - 1, y + 10, 0xff6a2a1a);
        text(text, x + 4, y + 2, 0xfffff3d6);
    }

    public void button(Area area, String label) {
        button(area, label, ButtonStyle.NORMAL, true);
    }

    public void button(Area area, String label, ButtonStyle style, boolean enabled) {
        ButtonState state = !enabled ? ButtonState.DISABLED : hovers(area) ? ButtonState.HOVERED : ButtonState.NORMAL;
        skin.button(graphics, area.x(), area.y(), area.w(), area.h(), style, state);
        Ink ink = skin.label(style, state);
        String fitted = TextLayout.fit(label, area.w() - 6, this::measure);
        textCenter(fitted, area.x() + area.w() / 2, area.y() + (area.h() - 7) / 2, ink.color(), ink.shadow());
    }

    /** With a symbol in front of the text. */
    public void button(Area area, BookIcon icon, String label, ButtonStyle style, boolean enabled) {
        ButtonState state = !enabled ? ButtonState.DISABLED : hovers(area) ? ButtonState.HOVERED : ButtonState.NORMAL;
        skin.button(graphics, area.x(), area.y(), area.w(), area.h(), style, state);
        Ink ink = skin.label(style, state);
        String fitted = TextLayout.fit(label, area.w() - icon.getWidth() - 11, this::measure);
        int x = area.x() + (area.w() - icon.getWidth() - 5 - measure(fitted)) / 2;
        icon(icon, x, area.y() + (area.h() - icon.getHeight()) / 2, ink.color());
        text(fitted, x + icon.getWidth() + 5, area.y() + (area.h() - 7) / 2, ink.color(), ink.shadow());
    }

    /** Hides everything that is drawn outside of the area. */
    public void clip(Area area, Runnable draw) {
        Area outside = clip;
        clip = outside == null ? area : outside.intersect(area);
        // Minecraft rounds down, so between two pixels the last row and column would be missing.
        Area whole = BookLayout.wholePixels(graphics.pose(), area);
        graphics.pose().pushMatrix();
        graphics.pose().identity();
        graphics.enableScissor(whole.x(), whole.y(), whole.x() + whole.w(), whole.y() + whole.h());
        graphics.pose().popMatrix();
        try {
            draw.run();
        } finally {
            graphics.disableScissor();
            clip = outside;
        }
    }
}
