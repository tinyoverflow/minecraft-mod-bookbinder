package me.tinyoverflow.bookbinder.internal;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;

public final class Stacks {
    private Stacks() {}

    /** Minecraft knows the properties of its items only after the first world was joined. */
    public static boolean ready(ItemLike item) {
        return item.asItem().builtInRegistryHolder().areComponentsBound();
    }

    /** Empty while Minecraft does not know its items yet, creating a stack would fail. */
    public static ItemStack of(ItemLike item) {
        return ready(item) ? new ItemStack(item) : ItemStack.EMPTY;
    }
}
