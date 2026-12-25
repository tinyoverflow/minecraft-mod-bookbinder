package me.tinyoverflow.bookbinder.api.widget;

import net.minecraft.network.chat.Component;

/** Something entries can be sorted by. */
public final class SortField {
    final Component name;
    final boolean descendingFirst;

    private SortField(Component name, boolean descendingFirst) {
        this.name = name;
        this.descendingFirst = descendingFirst;
    }

    /** Starts with the smallest. */
    public static SortField of(Component name) {
        return new SortField(name, false);
    }

    /** Starts with the largest, which matters most for amounts. */
    public SortField withDescendingFirst() {
        return new SortField(name, true);
    }
}
