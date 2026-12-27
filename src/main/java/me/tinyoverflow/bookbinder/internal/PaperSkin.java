package me.tinyoverflow.bookbinder.internal;

import static me.tinyoverflow.bookbinder.internal.BookbinderClient.rgb;

import me.tinyoverflow.bookbinder.api.BookColor;
import me.tinyoverflow.bookbinder.api.BookGround;
import me.tinyoverflow.bookbinder.api.BookSkin;
import me.tinyoverflow.bookbinder.api.ButtonState;
import me.tinyoverflow.bookbinder.api.ButtonStyle;
import me.tinyoverflow.bookbinder.api.Ink;
import me.tinyoverflow.bookbinder.api.SkinColors;
import me.tinyoverflow.bookbinder.api.TabSide;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

/** Book with its own textures from tools/GenerateTextures.java. The variant is "light" or "dark". */
public final class PaperSkin implements BookSkin {
    /** Both also in tools/GenerateTextures.java. */
    private static final int CRUMPLES = 6;
    private static final int CRUMPLE_SIZE = 256;

    /** The picture is as high as the largest book. A smaller one leaves out what is below this line. */
    private static final int CUT = 110;
    private static final int PICTURE = 512;

    private final String variant;
    private final boolean dark;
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
        dark = variant.equals("dark");
        page = dark
            ? new SkinColors(rgb(0xe59a68), rgb(0xeadfc9), rgb(0xab9a82), rgb(0xe8b36a), rgb(0x54463b), false)
            : new SkinColors(rgb(0x8c3b20), rgb(0x3b2714), rgb(0x80633d), rgb(0x8c3b20), rgb(0xc4a873), false);
        slotFill = rgb(dark ? 0x211b18 : 0xdcc798);
        primaryLabel = new Ink(rgb(dark ? 0xfff0dc : 0xfff3d6), false);
        noteEdge = rgb(dark ? 0x15110f : 0xb99f6e);
        note = rgb(dark ? 0x382f29 : 0xfbf1d6);
        bar = dark
            ? new BarColors(rgb(0x0c0806), rgb(0x1d1815), rgb(0xd8ccb4))
            : new BarColors(rgb(0x2a160c), rgb(0xd8c294), rgb(0xf4e6cb));
    }

    @Override public SkinColors getPage() { return page; }
    @Override public SkinColors getList() { return page; }
    @Override public Ink getField() { return new Ink(page.text(), false); }
    @Override public int getFieldHint() { return page.muted(); }
    @Override public int getSlotFill() { return slotFill; }
    @Override public int getSlotMuted() { return page.muted(); }

    @Override
    public void background(GuiGraphicsExtractor g, int x, int y) {
        book(g, x, y, 0, 0, BookLayout.WIDTH, BookLayout.height(), -1);
    }

    /** A part of the book, {@code partX} and {@code partY} are in the book. */
    private void book(GuiGraphicsExtractor g, int x, int y, int partX, int partY, int w, int h, int color) {
        int above = Math.clamp(CUT - partY, 0, h);
        int left = BookLayout.MAX_HEIGHT - BookLayout.height();
        if (above > 0) g.blit(RenderPipelines.GUI_TEXTURED, book, x, y, partX, partY, w, above, PICTURE, PICTURE, color);
        if (above < h) g.blit(RenderPipelines.GUI_TEXTURED, book, x, y + above, partX, partY + above + left, w, h - above, PICTURE, PICTURE, color);
    }

    /** Lists are written directly on the paper. */
    @Override
    public void listPanel(GuiGraphicsExtractor g, int x, int y, int w, int h) {}

    @Override
    public void tab(GuiGraphicsExtractor g, int x, int y, TabSide side, boolean active) {
        // One edge of it disappears under the book.
        draw(g, active ? tabActive : tab, x - (side == TabSide.RIGHT ? 2 : 1), y - (side == TabSide.BOTTOM ? 2 : 1), 28, 28);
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
        if (state == ButtonState.DISABLED) return new Ink(rgb(dark ? 0xab9a82 : 0x6b5030), false);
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
    public void noteShadow(GuiGraphicsExtractor g, int x, int y, int w, int h) {
        g.fill(x + 3, y + 4, x + 3 + w, y + 4 + h, 0x1a000000);
        g.fill(x + 2, y + 3, x + 2 + w, y + 3 + h, 0x1f000000);
        g.fill(x + 1, y + 2, x + 1 + w, y + 2 + h, 0x29000000);
    }

    @Override
    public void sheet(GuiGraphicsExtractor g, int x, int y, int w, int h, int number) {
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

    @Override
    public void roll(GuiGraphicsExtractor g, int x, int y, int w) {
        g.fill(x, y, x + w, y + 4, rgb(dark ? 0x54473d : 0xe3d2a4));
        g.fill(x, y, x + w, y + 1, rgb(dark ? 0x6b5b4e : 0xfff8e4));
        g.fill(x, y + 4, x + w, y + 5, rgb(dark ? 0x171310 : 0xa98f5f));
        g.fill(x, y + 5, x + w, y + 6, 0x29000000);
        g.fill(x, y + 6, x + w, y + 8, 0x14000000);
    }

    public static Identifier crumple(String variant, int number) {
        return BookbinderClient.id("textures/gui/note/" + variant + "_" + Math.floorMod(number, CRUMPLES) + ".png");
    }

    @Override
    public void bar(GuiGraphicsExtractor g, int x, int y, int w, int h, double share, double lost, BookColor color) {
        bar.draw(g, x, y, w, h, share, lost, getColor(color));
    }

    @Override
    public void segments(GuiGraphicsExtractor g, int x, int y, int w, int h, double[] ends, BookColor[] colors) {
        bar.draw(g, x, y, w, h, 0, 0, 0);
        // The longest one is at the bottom.
        for (int i = ends.length - 1; i >= 0; i--) if (ends[i] > 0) bar.part(g, x, y, h, (w - 2) * Math.min(1, ends[i]), getColor(colors[i]));
    }

    @Override
    public void cover(GuiGraphicsExtractor g, int x, int y, int w, int h, BookGround ground, double strength) {
        int alpha = (int) Math.round(255 * strength) << 24;
        if (ground == BookGround.NOTE) g.fill(x, y, x + w, y + h, alpha | note & 0xffffff);
        // The same part of the picture, so its pattern does not show where the cover ends.
        else book(g, x, y, x, y, w, h, alpha | 0xffffff);
    }

    @Override public int getColor(BookColor color) { return rgb(dark ? color.getDark() : color.getLight()); }
    @Override public int getOutline() { return bar.frame(); }
    @Override public int getYes() { return rgb(dark ? 0xa5cf72 : 0x4c7a2a); }
    @Override public int getNo() { return rgb(dark ? 0xe0805c : 0xa5452a); }
    @Override public int getHover() { return dark ? 0x29d9a441 : 0x38c49646; }
    @Override public int getMark() { return dark ? 0x61d9a441 : 0x80f0b83c; }

    @Override
    public void slider(GuiGraphicsExtractor g, int x, int y, int w, double share, boolean highlighted) {
        bar(g, x, y + 3, w, 4, share, 0, BookColor.GOLD);
        int brass = getColor(BookColor.GOLD);
        int left = x + (int) Math.round((w - 7) * Math.clamp(share, 0, 1));
        g.fill(left, y, left + 7, y + 10, bar.frame());
        g.fill(left + 1, y + 1, left + 6, y + 9, brass);
        if (highlighted) g.fill(left + 1, y + 1, left + 6, y + 9, 0x40ffffff);
        g.fill(left + 1, y + 1, left + 6, y + 2, 0x66ffffff);
        g.fill(left + 1, y + 8, left + 6, y + 9, 0x59240c04);
    }

    private static void draw(GuiGraphicsExtractor g, Identifier sprite, int x, int y, int w, int h) {
        g.blitSprite(RenderPipelines.GUI_TEXTURED, sprite, x, y, w, h);
    }
}
