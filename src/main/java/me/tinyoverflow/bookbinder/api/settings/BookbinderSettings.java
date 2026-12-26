package me.tinyoverflow.bookbinder.api.settings;

import net.minecraft.client.gui.screens.Screen;

/** Opens the book with the settings of all mods. */
public final class BookbinderSettings {
    private BookbinderSettings() {}

    /** Whether the mod has a chapter in the book. */
    public static boolean has(String modId) {
        return Registry.has(modId);
    }

    /** The table of contents.
     *  @param parent where Escape leads to, null for back to the game */
    public static Screen createScreen(Screen parent) {
        return new SettingsBook(parent, null);
    }

    /** The chapter of a mod. Without one it is the table of contents.
     *  @param parent where Escape and the arrow lead to, null for back to the game */
    public static Screen createScreen(Screen parent, String modId) {
        return new SettingsBook(parent, has(modId) ? modId : null);
    }
}
