package me.tinyoverflow.bookbinder.api.settings;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.chat.Component;

/** All settings of a mod, in categories. The first one is open at the beginning. */
public final class SettingsChapter {
    private final List<SettingsCategory> categories = new ArrayList<>();

    /** @param id different for each category of the chapter */
    public SettingsCategory addCategory(String id, Component title) {
        if (categories.stream().anyMatch(it -> it.getId().equals(id))) throw new IllegalArgumentException("Two categories have the same id: " + id);
        var category = new SettingsCategory(id, title);
        categories.add(category);
        return category;
    }

    List<SettingsCategory> getCategories() { return categories; }
}
