package me.tinyoverflow.bookbinder.internal.mixin;

import me.tinyoverflow.bookbinder.internal.selection.SelectionTool;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
abstract class MinecraftMixin {
    @Inject(method = "handleKeybinds", at = @At("HEAD"), cancellable = true)
    private void bookbinder$pick(CallbackInfo info) {
        if (!SelectionTool.isActive()) return;
        SelectionTool.handleKeys((Minecraft) (Object) this);
        info.cancel();
    }

    /** That is also called when the window loses the focus, which should not cancel anything. */
    @Inject(method = "pauseGame", at = @At("HEAD"), cancellable = true)
    private void bookbinder$cancel(CallbackInfo info) {
        if (!SelectionTool.isActive() || !((Minecraft) (Object) this).isWindowActive()) return;
        SelectionTool.cancel();
        info.cancel();
    }
}
