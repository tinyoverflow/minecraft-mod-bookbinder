package io.github.tinyoverflow.bookbinder.api;

import java.util.function.Supplier;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

/** A tab at the left edge of the book with the two pages it opens. */
public record BookTab(Identifier id, Component title, Supplier<ItemStack> icon, BookPage left, BookPage right) {}
