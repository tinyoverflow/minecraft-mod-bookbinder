package me.tinyoverflow.bookbinder.api;

import me.tinyoverflow.bookbinder.internal.BookClock;

/**
 * Whether anything may move. The player decides that for all mods, so there is no way to change it here.
 * Everything in Bookbinder follows it by itself, {@link Spring} too. Ask before you move something in another way.
 */
public final class Animations {
    private Animations() {}

    public static boolean areEnabled() {
        return BookClock.animated.getAsBoolean();
    }
}
