package me.tinyoverflow.bookbinder.api.widget;

import net.minecraft.network.chat.Component;

/** Something entries can be sorted by. {@code descendingFirst} is useful for amounts, where the largest matters most. */
public record SortField(Component name, boolean descendingFirst) {}
