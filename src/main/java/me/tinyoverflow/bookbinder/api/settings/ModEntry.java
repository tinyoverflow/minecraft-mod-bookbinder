package me.tinyoverflow.bookbinder.api.settings;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.fabricmc.loader.api.metadata.Person;
import net.minecraft.network.chat.Component;

/**
 * A line in the table of contents.
 *
 * @param version empty for the chapter of the library
 * @param hasChapter whether it can be opened in this book
 */
record ModEntry(String id, String name, String version, String description, String authors, String license, boolean hasChapter) {
    static final String OWN = "bookbinder";

    /** The settings for all mods. */
    static ModEntry own() {
        return new ModEntry(OWN, Component.translatable("bookbinder.settings.own").getString(), "", Component.translatable("bookbinder.settings.own.description").getString(), "", "", true);
    }

    static ModEntry of(ModContainer mod, boolean hasChapter) {
        var data = mod.getMetadata();
        return new ModEntry(data.getId(), data.getName(), data.getVersion().getFriendlyString(), data.getDescription(),
            data.getAuthors().stream().map(Person::getName).collect(Collectors.joining(", ")), String.join(", ", data.getLicense()), hasChapter);
    }

    static ModEntry of(String id) {
        return id.equals(OWN) ? own() : of(FabricLoader.getInstance().getModContainer(id).orElseThrow(), true);
    }

    /** The own chapter first, then all with a chapter, then the others. */
    static List<ModEntry> sort(List<ModEntry> mods) {
        return mods.stream().sorted(Comparator.<ModEntry, Integer>comparing(it -> it.id.equals(OWN) ? 0 : it.hasChapter ? 1 : 2)
            .thenComparing(it -> it.name.toLowerCase(Locale.ROOT)).thenComparing(ModEntry::id)).toList();
    }
}
