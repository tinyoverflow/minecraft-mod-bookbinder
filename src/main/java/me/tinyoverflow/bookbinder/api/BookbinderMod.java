package me.tinyoverflow.bookbinder.api;

import java.util.List;
import me.tinyoverflow.bookbinder.api.settings.SettingsChapter;

/**
 * Puts your mod into the book with the settings of all mods. Name the class in your {@code fabric.mod.json}:
 * <pre>{@code "entrypoints": { "bookbinder": ["com.example.MyBookbinder"] }}</pre>
 * It is only used once the game has started.
 */
public interface BookbinderMod {
    /** Called each time the player opens the chapter of your mod. In the main menu there is no world yet. */
    SettingsChapter createSettings();

    /** Your books with more than one tab, so players can arrange the tabs. */
    default List<BookInfo> getBooks() {
        return List.of();
    }

    /** Tells players about new versions of your mod, for example {@code UpdateSource.github("someone/their-mod")}. Null if it should not. */
    default UpdateSource getUpdates() {
        return null;
    }
}
