package me.tinyoverflow.bookbinder.internal.mixin;

import java.util.BitSet;
import me.tinyoverflow.bookbinder.internal.ToastOverlay;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.toasts.ToastManager;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Draws our toasts right after those of Minecraft, which is above the game and all screens. */
@Mixin(ToastManager.class)
abstract class ToastManagerMixin {
    @Shadow @Final private BitSet occupiedSlots;

    @Inject(method = "update", at = @At("HEAD"))
    private void bookbinder$update(CallbackInfo info) {
        ToastOverlay.get().update();
    }

    /** Not reached while the HUD is hidden, so nobody misses a toast. */
    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void bookbinder$draw(GuiGraphicsExtractor g, CallbackInfo info) {
        ToastOverlay.get().draw(g, (ToastManager) (Object) this, occupiedSlots.length());
    }
}
