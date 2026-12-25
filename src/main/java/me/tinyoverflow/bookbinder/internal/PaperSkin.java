package me.tinyoverflow.bookbinder.internal;

import static me.tinyoverflow.bookbinder.internal.BookbinderClient.rgb;

import me.tinyoverflow.bookbinder.api.BookSkin;
import me.tinyoverflow.bookbinder.api.ButtonState;
import me.tinyoverflow.bookbinder.api.ButtonStyle;
import me.tinyoverflow.bookbinder.api.Ink;
import me.tinyoverflow.bookbinder.api.SkinColors;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

/** Book with its own textures from tools/GenerateTextures.java. The variant is "light" or "dark". */
public final class PaperSkin implements BookSkin {
    /** Both also in tools/GenerateTextures.java. */
    private static final int CRUMPLES = 6;
    private static final int CRUMPLE_SIZE = 256;

    private final String variant;
    private final Identifier book;
    private final Identifier tab;
    private final Identifier tabActive;
    private final Identifier slot;
    private final Identifier slotHighlighted;
    private final Identifier selection;
    private final Identifier button;
    private final Identifier buttonHovered;
    private final Identifier buttonPrimary;
    private final Identifier buttonPrimaryHovered;
    private final Identifier field;
    private final Identifier scrollTrack;
    private final Identifier scrollThumb;
    private final SkinColors page;
    private final int slotFill;
    private final Ink primaryLabel;
    private final int noteEdge;
    private final int note;
    private final BarColors bar;

    public PaperSkin(String variant) {
        this.variant = variant;
        String folder = "book/" + variant + "/";
        book = BookbinderClient.id("textures/gui/book/" + variant + ".png");
        tab = BookbinderClient.id(folder + "tab");
        tabActive = BookbinderClient.id(folder + "tab_active");
        slot = BookbinderClient.id(folder + "slot");
        slotHighlighted = BookbinderClient.id(folder + "slot_highlighted");
        selection = BookbinderClient.id(folder + "selection");
        button = BookbinderClient.id(folder + "button");
        buttonHovered = BookbinderClient.id(folder + "button_hovered");
        buttonPrimary = BookbinderClient.id(folder + "button_primary");
        buttonPrimaryHovered = BookbinderClient.id(folder + "button_primary_hovered");
        field = BookbinderClient.id(folder + "field");
        scrollTrack = BookbinderClient.id(folder + "scroll_track");
        scrollThumb = BookbinderClient.id(folder + "scroll_thumb");
        boolean dark = variant.equals("dark");
        page = dark
            ? new SkinColors(rgb(0xe59a68), rgb(0xeadfc9), rgb(0xab9a82), rgb(0xe8b36a), rgb(0x54463b), false)
            : new SkinColors(rgb(0x8c3b20), rgb(0x3b2714), rgb(0x80633d), rgb(0x8c3b20), rgb(0xc4a873), false);
        slotFill = rgb(dark ? 0x211b18 : 0xdcc798);
        primaryLabel = new Ink(rgb(dark ? 0xfff0dc : 0xfff3d6), false);
        noteEdge = rgb(dark ? 0x15110f : 0xb99f6e);
        note = rgb(dark ? 0x382f29 : 0xfbf1d6);
        bar = dark
            ? new BarColors(rgb(0x0c0806), rgb(0x1d1815), rgb(0xeadfc9), rgb(0xa07a35), rgb(0xa5cf72))
            : new BarColors(rgb(0x2a160c), rgb(0xd8c294), rgb(0xfffaf0), rgb(0xd9a441), rgb(0x4c7a2a));
    }

    @Override public SkinColors getPage() { return page; }
    @Override public SkinColors getList() { return page; }
    @Override public Ink getField() { return new Ink(page.text(), false); }
    @Override public int getFieldHint() { return page.muted(); }
    @Override public int getSlotFill() { return slotFill; }
    @Override public int getSlotMuted() { return page.muted(); }

    @Override
    public void background(GuiGraphicsExtractor g, int x, int y) {
        g.blit(RenderPipelines.GUI_TEXTURED, book, x, y, 0f, 0f, BookLayout.WIDTH, BookLayout.HEIGHT, 512, 256);
    }

    /** Lists are written directly on the paper. */
    @Override
    public void listPanel(GuiGraphicsExtractor g, int x, int y, int w, int h) {}

    @Override
    public void tab(GuiGraphicsExtractor g, int x, int y, boolean active) {
        draw(g, active ? tabActive : tab, x - 1, y - 1, 27, 28);
    }

    @Override
    public void slot(GuiGraphicsExtractor g, int x, int y, boolean highlighted) {
        draw(g, highlighted ? slotHighlighted : slot, x, y, 18, 18);
    }

    @Override
    public void selection(GuiGraphicsExtractor g, int x, int y, int w, int h, boolean onList) {
        draw(g, selection, x, y, w, h);
    }

    @Override
    public void button(GuiGraphicsExtractor g, int x, int y, int w, int h, ButtonStyle style, ButtonState state) {
        boolean primary = style == ButtonStyle.PRIMARY && state != ButtonState.DISABLED;
        boolean hovered = state == ButtonState.HOVERED;
        draw(g, primary ? hovered ? buttonPrimaryHovered : buttonPrimary : hovered ? buttonHovered : button, x, y, w, h);
    }

    @Override
    public Ink label(ButtonStyle style, ButtonState state) {
        if (state == ButtonState.DISABLED) return new Ink(page.muted(), false);
        return style == ButtonStyle.PRIMARY ? primaryLabel : new Ink(page.text(), false);
    }

    @Override
    public void searchField(GuiGraphicsExtractor g, int x, int y, int w, int h) {
        draw(g, field, x, y, w, h);
    }

    @Override
    public void scrollbar(GuiGraphicsExtractor g, int x, int y, int h, int thumbY, int thumbH) {
        draw(g, scrollTrack, x, y, 5, h);
        draw(g, scrollThumb, x, thumbY, 5, thumbH);
    }

    @Override
    public void note(GuiGraphicsExtractor g, int x, int y, int w, int h, int number) {
        g.fill(x + 3, y + 4, x + 3 + w, y + 4 + h, 0x1a000000);
        g.fill(x + 2, y + 3, x + 2 + w, y + 3 + h, 0x1f000000);
        g.fill(x + 1, y + 2, x + 1 + w, y + 2 + h, 0x29000000);
        g.fill(x, y, x + w, y + h, noteEdge);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, note);
        // Different parts of the pattern, so six of them look like more
        int left = Math.floorMod(number * 13, 40);
        int top = Math.floorMod(number * 47, 60);
        for (int row = 1; row < h - 1; ) {
            int v = (top + row) % CRUMPLE_SIZE;
            int height = Math.min(CRUMPLE_SIZE - v, h - 1 - row);
            for (int column = 1; column < w - 1; ) {
                int u = (left + column) % CRUMPLE_SIZE;
                int width = Math.min(CRUMPLE_SIZE - u, w - 1 - column);
                g.blit(RenderPipelines.GUI_TEXTURED, crumple(variant, number), x + column, y + row, u, v, width, height, CRUMPLE_SIZE, CRUMPLE_SIZE);
                column += width;
            }
            row += height;
        }
    }

    public static Identifier crumple(String variant, int number) {
        return BookbinderClient.id("textures/gui/note/" + variant + "_" + Math.floorMod(number, CRUMPLES) + ".png");
    }

    @Override
    public void bar(GuiGraphicsExtractor g, int x, int y, int w, int h, double share, double lost, int color) {
        bar.draw(g, x, y, w, h, share, lost, color);
    }

    @Override public int getProgress() { return bar.progress(); }
    @Override public int getDone() { return bar.done(); }

    private static void draw(GuiGraphicsExtractor g, Identifier sprite, int x, int y, int w, int h) {
        g.blitSprite(RenderPipelines.GUI_TEXTURED, sprite, x, y, w, h);
    }
}
