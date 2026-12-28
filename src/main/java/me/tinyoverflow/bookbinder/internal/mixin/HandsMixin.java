package me.tinyoverflow.bookbinder.internal.mixin;

import me.tinyoverflow.bookbinder.internal.selection.SelectionTool;
import net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The hands stay with the player while the camera flies. */
@Mixin(FirstPersonHandsAndItemsRenderer.class)
abstract class HandsMixin {
    @Inject(method = "submitHandsWithItems", at = @At("HEAD"), cancellable = true)
    private void bookbinder$hide(CallbackInfo info) {
        if (SelectionTool.isFlying()) info.cancel();
    }
}
