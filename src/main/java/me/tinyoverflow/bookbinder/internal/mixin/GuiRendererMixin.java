package me.tinyoverflow.bookbinder.internal.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import me.tinyoverflow.bookbinder.internal.FadedGui;
import net.minecraft.client.gui.render.GuiRenderer;
import net.minecraft.client.renderer.state.gui.GuiItemRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Minecraft cannot draw items half transparent. */
@Mixin(GuiRenderer.class)
abstract class GuiRendererMixin {
    @ModifyExpressionValue(method = "submitBlitFromItemAtlas", at = @At(value = "CONSTANT", args = "intValue=-1"))
    private int bookbinder$fade(int color, @Local(argsOnly = true) GuiItemRenderState item) { return FadedGui.tint(item, color); }

    @Inject(method = "render", at = @At("TAIL"))
    private void bookbinder$endFrame(CallbackInfo info) { FadedGui.endFrame(); }
}
