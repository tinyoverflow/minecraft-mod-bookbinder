package me.tinyoverflow.bookbinder.internal.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import me.tinyoverflow.bookbinder.internal.selection.SelectionTool;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LivingEntityRenderer.class)
abstract class LivingEntityRendererMixin {
    /** Minecraft never shows players their own name, but takes the free camera for somebody else. */
    @ModifyReturnValue(method = "shouldShowName(Lnet/minecraft/world/entity/LivingEntity;D)Z", at = @At("RETURN"))
    private boolean bookbinder$hideOwnName(boolean shown, LivingEntity entity) {
        return shown && !(SelectionTool.isFlying() && entity == Minecraft.getInstance().player);
    }
}
