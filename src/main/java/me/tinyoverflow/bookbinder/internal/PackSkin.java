package me.tinyoverflow.bookbinder.internal;

import static me.tinyoverflow.bookbinder.internal.BookbinderClient.rgb;

import com.mojang.blaze3d.platform.NativeImage;
import me.tinyoverflow.bookbinder.api.BookColor;
import me.tinyoverflow.bookbinder.api.BookGround;
import me.tinyoverflow.bookbinder.api.BookSkin;
import me.tinyoverflow.bookbinder.api.ButtonState;
import me.tinyoverflow.bookbinder.api.ButtonStyle;
import me.tinyoverflow.bookbinder.api.Ink;
import me.tinyoverflow.bookbinder.api.SkinColors;
import me.tinyoverflow.bookbinder.api.TabSide;
import java.io.IOException;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.resources.metadata.gui.GuiMetadataSection;
import net.minecraft.client.resources.metadata.gui.GuiSpriteScaling;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;

/**
 * Book made of the stretchable GUI sprites of the active resource pack.
 * The text colors follow the measured brightness, packs do not have to prepare anything.
 */
public final class PackSkin implements BookSkin {
    private static final double DARK_PANEL = 125;
    private static final double DARK_LIST = 150;

    private static final Identifier PANEL = Identifier.withDefaultNamespace("popup/background");
    private static final Identifier LIST = Identifier.withDefaultNamespace("recipe_book/overlay_recipe");
    private static final Identifier SLOT = Identifier.withDefaultNamespace("container/slot");
    private static final Identifier BUTTON = Identifier.withDefaultNamespace("widget/button");
    private static final Identifier BUTTON_HOVERED = Identifier.withDefaultNamespace("widget/button_highlighted");
    private static final Identifier BUTTON_DISABLED = Identifier.withDefaultNamespace("widget/button_disabled");
    private static final Identifier FIELD = Identifier.withDefaultNamespace("widget/text_field");
    private static final Identifier SLIDER = Identifier.withDefaultNamespace("widget/slider_handle");
    private static final Identifier SLIDER_HOVERED = Identifier.withDefaultNamespace("widget/slider_handle_highlighted");
    private static final Identifier SCROLL_THUMB = Identifier.withDefaultNamespace("widget/scroller");
    private static final Identifier SCROLL_TRACK = Identifier.withDefaultNamespace("widget/scroller_background");

    /** Texture files of all sprites in use. */
    static final List<Identifier> TEXTURES = Stream.of(PANEL, LIST, SLOT, BUTTON, BUTTON_HOVERED, BUTTON_DISABLED, FIELD, SLIDER, SLIDER_HOVERED, SCROLL_THUMB, SCROLL_TRACK)
        .map(PackSkin::texture).toList();

    private static final BarColors BAR = new BarColors(rgb(0x202020), rgb(0x8b8b8b), rgb(0xf0ece4));

    private final SkinColors page;
    private final SkinColors list;
    private final int pageFill;
    private final int listFill;
    private final int slotFill;
    private final int slotMuted;

    PackSkin(ResourceManager manager) throws IOException {
        int[] panel = center(manager, PANEL);
        int[] entry = center(manager, LIST);
        page = colors(Luminance.averageLuminance(panel) < DARK_PANEL);
        list = colors(Luminance.averageLuminance(entry) < DARK_LIST);
        pageFill = Luminance.averageFill(panel);
        listFill = Luminance.averageFill(entry);
        int[] slot = center(manager, SLOT);
        slotFill = Luminance.averageColor(slot);
        slotMuted = rgb(Luminance.averageLuminance(slot) < DARK_LIST ? 0xd8d8d8 : 0x404040);
    }

    @Override public SkinColors getPage() { return page; }
    @Override public SkinColors getList() { return list; }
    @Override public Ink getField() { return new Ink(rgb(0xe0e0e0), true); }
    @Override public int getFieldHint() { return rgb(0x9a9a9a); }
    @Override public int getSlotFill() { return slotFill; }
    @Override public int getSlotMuted() { return slotMuted; }

    @Override
    public void background(GuiGraphicsExtractor g, int x, int y) {
        draw(g, PANEL, x, y, BookLayout.WIDTH, BookLayout.height());
    }

    @Override
    public void listPanel(GuiGraphicsExtractor g, int x, int y, int w, int h) {
        draw(g, LIST, x, y, w, h);
    }

    @Override
    public void tab(GuiGraphicsExtractor g, int x, int y, TabSide side, boolean active) {
        // Longer than the visible part: one border disappears under the book.
        int hidden = side == TabSide.LEFT || side == TabSide.TOP ? 3 : 8;
        if (side.isHorizontal()) draw(g, PANEL, x - 1, y - hidden, 28, 36);
        else draw(g, PANEL, x - hidden, y - 1, 36, 28);
        if (active) return;
        if (side.isHorizontal()) g.fill(x + 1, y + (side == TabSide.TOP ? -1 : 0), x + 25, y + (side == TabSide.TOP ? 25 : 26), 0x40000000);
        else g.fill(x + (side == TabSide.LEFT ? -1 : 0), y + 1, x + (side == TabSide.LEFT ? 25 : 26), y + 25, 0x40000000);
    }

    @Override
    public void slot(GuiGraphicsExtractor g, int x, int y, boolean highlighted) {
        draw(g, SLOT, x, y, 18, 18);
        if (highlighted) g.fill(x + 1, y + 1, x + 17, y + 17, 0x80ffffff);
    }

    @Override
    public void selection(GuiGraphicsExtractor g, int x, int y, int w, int h, boolean onList) {
        boolean light = (onList ? list : page).shadow();
        g.fill(x, y, x + w, y + h, light ? 0x28ffffff : 0x60ffffff);
        g.outline(x, y, w, h, light ? -1 : rgb(0x303030));
    }

    @Override
    public void button(GuiGraphicsExtractor g, int x, int y, int w, int h, ButtonStyle style, ButtonState state) {
        draw(g, switch (state) {
            case NORMAL -> BUTTON;
            case HOVERED -> BUTTON_HOVERED;
            case DISABLED -> BUTTON_DISABLED;
        }, x, y, w, h);
    }

    @Override
    public Ink label(ButtonStyle style, ButtonState state) {
        return new Ink(rgb(state == ButtonState.DISABLED ? 0xa0a0a0 : 0xffffff), true);
    }

    @Override
    public void searchField(GuiGraphicsExtractor g, int x, int y, int w, int h) {
        draw(g, FIELD, x - 2, y, w + 2, h);
    }

    @Override
    public void scrollbar(GuiGraphicsExtractor g, int x, int y, int h, int thumbY, int thumbH) {
        draw(g, SCROLL_TRACK, x, y, 6, h);
        draw(g, SCROLL_THUMB, x, thumbY, 6, thumbH);
    }

    /** The frame of the pack has its own. */
    @Override
    public void noteShadow(GuiGraphicsExtractor g, int x, int y, int w, int h) {}

    @Override
    public void roll(GuiGraphicsExtractor g, int x, int y, int w) {
        g.fill(x, y, x + w, y + 5, pageFill);
        g.fill(x, y, x + w, y + 1, 0x66ffffff);
        g.fill(x, y + 4, x + w, y + 5, 0x80000000);
        g.fill(x, y + 5, x + w, y + 8, 0x20000000);
    }

    @Override
    public void sheet(GuiGraphicsExtractor g, int x, int y, int w, int h, int number) {
        // The frame is thicker than the edge of paper, slightly higher it does not touch the text.
        draw(g, PANEL, x, y - 1, w, h + 2);
    }

    @Override
    public void bar(GuiGraphicsExtractor g, int x, int y, int w, int h, double share, double lost, BookColor color) {
        BAR.draw(g, x, y, w, h, share, lost, getColor(color));
    }

    @Override
    public void segments(GuiGraphicsExtractor g, int x, int y, int w, int h, double[] ends, BookColor[] colors) {
        BAR.draw(g, x, y, w, h, 0, 0, 0);
        // The longest one is at the bottom.
        for (int i = ends.length - 1; i >= 0; i--) if (ends[i] > 0) BAR.part(g, x, y, h, (w - 2) * Math.min(1, ends[i]), getColor(colors[i]));
    }

    @Override
    public void cover(GuiGraphicsExtractor g, int x, int y, int w, int h, BookGround ground, double strength) {
        int color = ground == BookGround.LIST ? listFill : pageFill;
        g.fill(x, y, x + w, y + h, (int) Math.round((color >>> 24) * strength) << 24 | color & 0xffffff);
    }

    @Override public int getColor(BookColor color) { return rgb(color.getLight()); }
    @Override public int getOutline() { return BAR.frame(); }
    @Override public int getYes() { return rgb(page.shadow() ? 0x8fe05a : 0x2f7d1e); }
    @Override public int getNo() { return rgb(page.shadow() ? 0xff8066 : 0xa8301c); }
    @Override public int getHover() { return page.shadow() ? 0x28ffffff : 0x50ffffff; }
    @Override public int getMark() { return page.shadow() ? 0x70d9a441 : 0x90f0b83c; }

    @Override
    public void slider(GuiGraphicsExtractor g, int x, int y, int w, double share, boolean highlighted) {
        BAR.draw(g, x, y + 3, w, 4, share, 0, getColor(BookColor.GOLD));
        draw(g, highlighted ? SLIDER_HOVERED : SLIDER, x + (int) Math.round((w - 7) * Math.clamp(share, 0, 1)), y, 7, 10);
    }

    private static void draw(GuiGraphicsExtractor g, Identifier sprite, int x, int y, int w, int h) {
        g.blitSprite(RenderPipelines.GUI_TEXTURED, sprite, x, y, w, h);
    }

    private static Identifier texture(Identifier sprite) {
        return sprite.withPath(path -> "textures/gui/sprites/" + path + ".png");
    }

    private static SkinColors colors(boolean dark) {
        return dark
            ? new SkinColors(-1, rgb(0xf4f4f4), rgb(0xc0c0c0), -1, 0x50ffffff, true)
            : new SkinColors(rgb(0x303030), rgb(0x303030), rgb(0x5a5a5a), rgb(0x303030), 0x40000000, false);
    }

    /** Pixels in the middle of the image, without the border named in the metadata of the pack. */
    private static int[] center(ResourceManager manager, Identifier sprite) throws IOException {
        Resource resource = manager.getResourceOrThrow(texture(sprite));
        GuiSpriteScaling scaling = resource.metadata().getSection(GuiMetadataSection.TYPE).map(GuiMetadataSection::scaling).orElse(null);
        try (var stream = resource.open(); var image = NativeImage.read(stream)) {
            int left = image.getWidth() / 8;
            int top = image.getHeight() / 8;
            int right = left;
            int bottom = top;
            if (scaling instanceof GuiSpriteScaling.NineSlice slice) {
                double factor = (double) image.getWidth() / slice.width();
                left = (int) (slice.border().left() * factor);
                top = (int) (slice.border().top() * factor);
                right = (int) (slice.border().right() * factor);
                bottom = (int) (slice.border().bottom() * factor);
            }
            int width = Math.max(0, image.getWidth() - right - left);
            int height = Math.max(0, image.getHeight() - bottom - top);
            int[] pixels = new int[width * height];
            for (int y = 0; y < height; y++) for (int x = 0; x < width; x++) pixels[y * width + x] = image.getPixel(left + x, top + y);
            return pixels;
        }
    }
}
