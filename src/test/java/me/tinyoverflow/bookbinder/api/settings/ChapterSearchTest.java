package me.tinyoverflow.bookbinder.api.settings;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import me.tinyoverflow.bookbinder.api.SearchQuery;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import net.minecraft.network.chat.Component;

class ChapterSearchTest {
    private final SettingsChapter chapter = new SettingsChapter();

    private static <T> SettingValue<T> value(T value) {
        return SettingValue.of(value, () -> value, it -> {});
    }

    @BeforeEach void setUp() {
        chapter.addCategory("marking", Component.literal("Markierung")).add(
            Setting.toggle(Component.literal("Durch Wände"), value(true)).setDescription(Component.literal("Auch wenn etwas davor steht.")),
            Setting.choice(Component.literal("Einsortieren"), List.of(1, 2), it -> Component.literal(it == 1 ? "beste Kiste" : "alle Kisten"), value(1))
                .setDescription(it -> Component.literal(it == 1 ? "Wohin das Item gehört." : "Blau enthält am meisten.")));
        chapter.addCategory("worlds", Component.literal("Welten")).setPage(() -> null, Component.literal("umbenennen"));
    }

    /** For example "marking 1, worlds 0" with the number of settings. */
    private String find(String text) {
        return String.join(", ", ChapterSearch.find(chapter, SearchQuery.of(text)).stream().map(it -> it.category().getId() + " " + it.settings().size()).toList());
    }

    @Test void everythingIsThereWithoutASearch() { assertEquals("marking 2, worlds 0", find(" ")); }
    @Test void ignoresCaseAndAccents() { assertEquals("marking 1", find("WANDE")); }
    @Test void findsDescriptions() { assertEquals("marking 1", find("davor")); }
    @Test void findsAllValuesAndTheirDescriptions() {
        assertEquals("marking 1", find("alle"));
        assertEquals("marking 1", find("blau"));
    }
    @Test void onAndOffAreNotFound() { assertEquals("", find("settings.on")); }
    @Test void aCategoryBringsAllItsSettings() { assertEquals("marking 2", find("markierung")); }
    @Test void everyWordHasToOccur() {
        assertEquals("marking 1", find("markierung kiste"));
        assertEquals("", find("markierung umbenennen"));
    }
    @Test void pagesAreFoundByTheirWords() { assertEquals("worlds 0", find("umbenennen")); }
    @Test void hiddenSettingsAreNotFound() {
        boolean[] visible = {false};
        chapter.addCategory("colors", Component.literal("Farben")).add(
            Setting.toggle(Component.literal("Rot"), value(true)),
            Setting.toggle(Component.literal("Blassrot"), value(true)).setVisible(() -> visible[0]));
        assertEquals("colors 1", find("rot"));
        visible[0] = true;
        assertEquals("colors 2", find("rot"));
    }
    @Test void aCategoryWithoutVisibleSettingsDisappears() {
        chapter.addCategory("colors", Component.literal("Farben")).add(Setting.toggle(Component.literal("Rot"), value(true)).setVisible(() -> false));
        chapter.addCategory("sounds", Component.literal("Klang")).setVisible(() -> false).add(Setting.toggle(Component.literal("Laut"), value(true)));
        assertEquals("marking 2, worlds 0", find(""));
    }
}
