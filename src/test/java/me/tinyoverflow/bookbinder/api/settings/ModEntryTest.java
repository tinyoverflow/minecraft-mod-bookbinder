package me.tinyoverflow.bookbinder.api.settings;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

class ModEntryTest {
    private static ModEntry mod(String id, String name, boolean chapter) {
        return new ModEntry(id, name, "1", "", "", "", chapter, false);
    }

    @Test void chaptersComeFirst() {
        var sorted = ModEntry.sort(List.of(mod("a", "Atlas", false), mod("z", "zebra", true), mod("k", "Kiste", true), mod(ModEntry.OWN, "Zuletzt", true)));
        assertEquals(List.of(ModEntry.OWN, "k", "z", "a"), sorted.stream().map(ModEntry::id).toList());
    }
}
