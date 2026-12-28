package me.tinyoverflow.bookbinder.internal.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import me.tinyoverflow.bookbinder.internal.selection.SelectionTool;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.extract.LevelExtractor;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelExtractor.class)
abstract class LevelExtractorMixin {
    @Shadow
    public abstract Gizmos.TemporaryCollection collectPerFrameMainThreadGizmos();

    /** The last moment for something that should be seen in the same frame. */
    @Inject(method = "extractGizmos", at = @At("HEAD"))
    private void bookbinder$drawSelection(CallbackInfo info) {
        // A screenshot can be drawn in the middle of a tick, where they would be collected for later.
        try (var ignored = collectPerFrameMainThreadGizmos()) {
            SelectionTool.frame(Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false));
        }
    }

    /** Minecraft only shows the player if the camera belongs to them. While it flies, they should see where they stand, but not their head from inside. */
    @ModifyExpressionValue(method = "extractVisibleEntities", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Camera;entity()Lnet/minecraft/world/entity/Entity;", ordinal = 3))
    private Entity bookbinder$showPlayer(Entity entity) {
        return SelectionTool.isPlayerInView() ? Minecraft.getInstance().player : entity;
    }
}
