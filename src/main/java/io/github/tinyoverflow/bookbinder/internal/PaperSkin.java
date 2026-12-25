package io.github.tinyoverflow.bookbinder.internal;

import static io.github.tinyoverflow.bookbinder.internal.BookbinderClient.rgb;

import io.github.tinyoverflow.bookbinder.api.BookSkin;
import io.github.tinyoverflow.bookbinder.api.ButtonState;
import io.github.tinyoverflow.bookbinder.api.ButtonStyle;
import io.github.tinyoverflow.bookbinder.api.Ink;
import io.github.tinyoverflow.bookbinder.api.SkinColors;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

/** Book with its own textures from tools/GenerateTextures.java. The variant is "light" or "dark". */
public final class PaperSkin implements BookSkin {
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

    public PaperSkin(String variant) {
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

    private static void draw(GuiGraphicsExtractor g, Identifier sprite, int x, int y, int w, int h) {
        g.blitSprite(RenderPipelines.GUI_TEXTURED, sprite, x, y, w, h);
    }
}
