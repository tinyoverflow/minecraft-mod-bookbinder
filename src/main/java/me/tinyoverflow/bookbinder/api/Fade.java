package me.tinyoverflow.bookbinder.api;

import java.util.function.Consumer;
import me.tinyoverflow.bookbinder.internal.FadedGui;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.state.gui.pip.PictureInPictureRenderState;

/** Draws something half transparent, with its texts, items and pictures. For something that appears or disappears softly. */
public final class Fade {
    /** Nothing is there, so nothing reacts to the mouse. */
    private static final int NOWHERE = -9999;

    private Fade() {}

    /**
     * Everything that is drawn with the graphics given to {@code draw} is faded. They start at the same position and size as
     * {@code graphics}, but without its clipping.
     *
     * @param alpha 0 for nothing, 1 for everything
     */
    public static void draw(GuiGraphicsExtractor graphics, double alpha, Consumer<GuiGraphicsExtractor> draw) {
        if (alpha <= 0) return;
        if (alpha >= 1) {
            draw.accept(graphics);
            return;
        }
        var faded = new GuiGraphicsExtractor(Minecraft.getInstance(), new FadedGui(graphics.guiRenderState, (float) alpha), NOWHERE, NOWHERE);
        faded.pose().set(graphics.pose());
        draw.accept(faded);
    }

    /**
     * The color for the image of a picture in 3D, white without fading. Only for a {@code PictureInPictureRenderer} that puts its
     * image on the screen itself, the ones of Minecraft fade already.
     */
    public static int getTint(PictureInPictureRenderState picture) { return FadedGui.tint(picture, -1); }
}
