package me.tinyoverflow.bookbinder.internal.mixin;

import me.tinyoverflow.bookbinder.internal.ToastOverlay;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.toasts.NowPlayingToast;
import net.minecraft.client.gui.screens.PauseScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Notices when the name of the music is shown at the top left. Only cosmetic, so it may fail with other versions or mods. */
@Mixin(NowPlayingToast.class)
abstract class NowPlayingToastMixin {
    @Inject(method = "xPos", at = @At("HEAD"), require = 0)
    private void bookbinder$shown(int screenWidth, float visiblePortion, CallbackInfoReturnable<Float> info) {
        if (visiblePortion > 0) ToastOverlay.get().showMusic();
    }

    /** The pause screen draws it on its own. */
    @Inject(method = "extractToast", at = @At("HEAD"), require = 0)
    private static void bookbinder$paused(GuiGraphicsExtractor g, Font font, CallbackInfo info) {
        if (Minecraft.getInstance().gui.screen() instanceof PauseScreen) ToastOverlay.get().showMusic();
    }
}
