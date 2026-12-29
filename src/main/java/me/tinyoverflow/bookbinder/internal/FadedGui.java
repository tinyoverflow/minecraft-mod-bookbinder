package me.tinyoverflow.bookbinder.internal;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import java.util.IdentityHashMap;
import java.util.Map;
import me.tinyoverflow.bookbinder.internal.mixin.GuiTextRenderStateAccessor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.state.gui.BlitRenderState;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import net.minecraft.client.renderer.state.gui.GuiItemRenderState;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.client.renderer.state.gui.GuiTextRenderState;
import net.minecraft.client.renderer.state.gui.pip.PictureInPictureRenderState;

/** Passes everything on to the interface, but half transparent. */
public final class FadedGui extends GuiRenderState {
    /** Items and pictures become a texture later. The mixins look here how transparent it is, until the frame is done. */
    private static final Map<Object, Float> ALPHAS = new IdentityHashMap<>();

    /** Null while the constructor of Minecraft runs. */
    private final GuiRenderState target;
    private final float alpha;

    public FadedGui(GuiRenderState target, float alpha) {
        this.target = target;
        this.alpha = alpha;
    }

    /** The color for the texture of an item or a picture. Its colors are already multiplied by their alpha. */
    public static int tint(Object state, int color) {
        var alpha = ALPHAS.get(state);
        return alpha == null ? color : Math.round(alpha * 255) * 0x01010101;
    }

    public static void endFrame() { ALPHAS.clear(); }

    private int fade(int color) { return Math.round((color >>> 24) * alpha) << 24 | color & 0xffffff; }

    @Override
    public void nextStratum() {
        if (target == null) super.nextStratum();
        else target.nextStratum();
    }

    @Override
    public void up() { target.up(); }

    @Override
    public void addGuiElement(GuiElementRenderState element) { target.addGuiElement(new Element(element, this)); }

    @Override
    public void addBlitToCurrentLayer(BlitRenderState blit) { target.addGuiElement(new Element(blit, this)); }

    @Override
    public void addGlyphToCurrentLayer(GuiElementRenderState glyph) { target.addGlyphToCurrentLayer(new Element(glyph, this)); }

    @Override
    public void addText(GuiTextRenderState text) {
        var from = (GuiTextRenderStateAccessor) (Object) text;
        target.addText(new GuiTextRenderState(from.bookbinder$getFont(), from.bookbinder$getText(), text.pose, from.bookbinder$getX(), from.bookbinder$getY(),
            fade(from.bookbinder$getColor()), fade(from.bookbinder$getBackgroundColor()), from.bookbinder$hasDropShadow(), from.bookbinder$includesEmpty(), text.scissor));
    }

    @Override
    public void addItem(GuiItemRenderState item) {
        ALPHAS.put(item, alpha);
        target.addItem(item);
    }

    @Override
    public void addPicturesInPictureState(PictureInPictureRenderState picture) {
        ALPHAS.put(picture, alpha);
        target.addPicturesInPictureState(picture);
    }

    private record Element(GuiElementRenderState original, FadedGui gui) implements GuiElementRenderState {
        @Override
        public void buildVertices(VertexConsumer consumer) { original.buildVertices(new Corners(consumer, gui)); }
        @Override
        public RenderPipeline pipeline() { return original.pipeline(); }
        @Override
        public TextureSetup textureSetup() { return original.textureSetup(); }
        @Override
        public ScreenRectangle scissorArea() { return original.scissorArea(); }
        @Override
        public ScreenRectangle bounds() { return original.bounds(); }
    }

    /** The same corners with a weaker color. */
    private record Corners(VertexConsumer to, FadedGui gui) implements VertexConsumer {
        @Override
        public VertexConsumer addVertex(float x, float y, float z) { to.addVertex(x, y, z); return this; }
        @Override
        public VertexConsumer setUv(float u, float v) { to.setUv(u, v); return this; }
        @Override
        public VertexConsumer setUv1(int u, int v) { to.setUv1(u, v); return this; }
        @Override
        public VertexConsumer setUv2(int u, int v) { to.setUv2(u, v); return this; }
        @Override
        public VertexConsumer setUv3(float u, float v) { to.setUv3(u, v); return this; }
        @Override
        public VertexConsumer setNormal(float x, float y, float z) { to.setNormal(x, y, z); return this; }
        @Override
        public VertexConsumer setLineWidth(float width) { to.setLineWidth(width); return this; }
        @Override
        public VertexConsumer setColor(int color) { to.setColor(gui.fade(color)); return this; }
        @Override
        public VertexConsumer setColor(int r, int g, int b, int a) { to.setColor(r, g, b, Math.round(a * gui.alpha)); return this; }
    }
}
