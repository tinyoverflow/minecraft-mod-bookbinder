package me.tinyoverflow.bookbinder.api;

import me.tinyoverflow.bookbinder.internal.ToastOverlay;

/**
 * Shows short messages in the style of the book, in the game and above open screens.
 * Everything can be called from any thread and at any time, even while the game is starting.
 * Position, time and which mods may show toasts are up to the player.
 */
public final class Toasts {
    private Toasts() {}

    /** At most three toasts are visible, others wait. If more than 20 of a mod are waiting, new ones are dropped. */
    public static void show(BookToast toast) {
        if (toast.getModId() == null || toast.getModId().isBlank()) throw new IllegalArgumentException("The toast needs a mod id");
        if (toast.isStaying() && toast.getId() == null) throw new IllegalArgumentException("A toast that stays needs an id, otherwise nobody can close it");
        ToastOverlay.get().show(toast);
    }

    /** Does nothing if there is no such toast. */
    public static void close(String modId, String id) {
        ToastOverlay.get().close(modId, id);
    }
}
