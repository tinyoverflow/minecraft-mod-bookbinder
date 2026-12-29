package me.tinyoverflow.bookbinder.internal.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import me.tinyoverflow.bookbinder.internal.FadedGui;
import net.minecraft.client.gui.render.pip.PictureInPictureRenderer;
import net.minecraft.client.renderer.state.gui.pip.PictureInPictureRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The same for mobs and other pictures in 3D. */
@Mixin(PictureInPictureRenderer.class)
abstract class PictureInPictureRendererMixin {
    @ModifyExpressionValue(method = "blitTexture", at = @At(value = "CONSTANT", args = "intValue=-1"))
    private int bookbinder$fade(int color, @Local(argsOnly = true) PictureInPictureRenderState picture) { return FadedGui.tint(picture, color); }
}
