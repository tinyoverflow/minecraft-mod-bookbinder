package me.tinyoverflow.bookbinder.api.settings;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import me.tinyoverflow.bookbinder.api.BookPage;
import net.minecraft.network.chat.Component;

/** Settings that belong together. Create it with {@link SettingsChapter#addCategory}. */
public final class SettingsCategory {
    private final String id;
    private final Component title;
    private final List<Setting<?>> settings = new ArrayList<>();
    private Component description;
    private Component group;
    private Supplier<Component> unavailable = () -> null;
    /** Null without a page of its own. */
    private Supplier<? extends BookPage> page;
    private List<Component> words = List.of();

    SettingsCategory(String id, Component title) {
        this.id = id;
        this.title = title;
    }

    /** Stands on the note as long as no setting is chosen. */
    public SettingsCategory setDescription(Component description) {
        this.description = description;
        return this;
    }

    /** Heading above the category in the list. Categories of the same group have to follow each other. */
    public SettingsCategory setGroup(Component group) {
        this.group = group;
        return this;
    }

    /** @param reason what the player has to do to use it, for example to join a world. Null while it is available */
    public SettingsCategory setUnavailable(Supplier<Component> reason) {
        unavailable = reason;
        return this;
    }

    public SettingsCategory add(Setting<?>... settings) {
        this.settings.addAll(List.of(settings));
        return this;
    }

    /**
     * Shows a page of your own instead of settings, with its own heading and, if you like, its own note. Use {@link BookPage#right} or an XML page for the right side.
     *
     * @param page called when the category is opened for the first time and is available
     * @param words what the search can find it by, apart from its title and description
     */
    public SettingsCategory setPage(Supplier<? extends BookPage> page, Component... words) {
        this.page = page;
        this.words = List.of(words);
        return this;
    }

    String getId() { return id; }

    Component getTitle() { return title; }

    /** Null for none. */
    Component getDescription() { return description; }

    Component getGroup() { return group; }

    Component getUnavailable() { return unavailable.get(); }

    List<Setting<?>> getSettings() { return settings; }

    boolean hasPage() { return page != null; }

    BookPage createPage() {
        BookPage created = page.get();
        if (created == null) throw new IllegalStateException("setPage has returned no page");
        return created;
    }

    List<Component> getWords() { return words; }
}
