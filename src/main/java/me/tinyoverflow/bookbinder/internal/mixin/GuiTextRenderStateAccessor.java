package me.tinyoverflow.bookbinder.internal.mixin;

import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.state.gui.GuiTextRenderState;
import net.minecraft.util.FormattedCharSequence;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(GuiTextRenderState.class)
public interface GuiTextRenderStateAccessor {
    @Accessor("font") Font bookbinder$getFont();
    @Accessor("text") FormattedCharSequence bookbinder$getText();
    @Accessor("x") int bookbinder$getX();
    @Accessor("y") int bookbinder$getY();
    @Accessor("color") int bookbinder$getColor();
    @Accessor("backgroundColor") int bookbinder$getBackgroundColor();
    @Accessor("dropShadow") boolean bookbinder$hasDropShadow();
    @Accessor("includeEmpty") boolean bookbinder$includesEmpty();
}
