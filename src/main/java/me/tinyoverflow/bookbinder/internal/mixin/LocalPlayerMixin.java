package me.tinyoverflow.bookbinder.internal.mixin;

import me.tinyoverflow.bookbinder.internal.selection.SelectionTool;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The server still has to know where the player is, for example when water carries them away while the camera flies. */
@Mixin(LocalPlayer.class)
abstract class LocalPlayerMixin {
    @Inject(method = "isControlledCamera", at = @At("HEAD"), cancellable = true)
    private void bookbinder$stay(CallbackInfoReturnable<Boolean> info) {
        if (SelectionTool.isFlying()) info.setReturnValue(true);
    }
}
