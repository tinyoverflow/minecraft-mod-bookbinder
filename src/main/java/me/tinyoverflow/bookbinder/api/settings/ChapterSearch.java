package me.tinyoverflow.bookbinder.api.settings;

import java.util.ArrayList;
import java.util.List;
import me.tinyoverflow.bookbinder.api.SearchQuery;
import net.minecraft.network.chat.Component;

/** What is left of a chapter during a search. Every word has to occur somewhere in the category together with one of its settings. */
final class ChapterSearch {
    /** @param settings only those that match, empty for a page of its own */
    record Found(SettingsCategory category, List<Setting<?>> settings) {}

    private ChapterSearch() {}

    /** Without words this is everything. */
    static List<Found> find(SettingsChapter chapter, SearchQuery query) {
        var found = new ArrayList<Found>();
        for (SettingsCategory category : chapter.getCategories()) {
            if (!category.isVisible()) continue;
            if (query.isEmpty()) {
                found.add(new Found(category, category.getVisibleSettings()));
            } else if (category.hasPage()) {
                var texts = new ArrayList<String>();
                if (category.getDescription() != null) texts.add(category.getDescription().getString());
                category.getWords().stream().map(Component::getString).forEach(texts::add);
                if (matches(category, texts, query)) found.add(new Found(category, List.of()));
            } else {
                List<Setting<?>> settings = new ArrayList<>();
                for (Setting<?> setting : category.getVisibleSettings()) if (matches(category, setting.getSearchTexts(), query)) settings.add(setting);
                if (!settings.isEmpty()) found.add(new Found(category, settings));
            }
        }
        return found;
    }

    private static boolean matches(SettingsCategory category, List<String> texts, SearchQuery query) {
        var all = new ArrayList<>(texts);
        all.add(category.getTitle().getString());
        return query.matches(all.toArray(String[]::new));
    }
}
