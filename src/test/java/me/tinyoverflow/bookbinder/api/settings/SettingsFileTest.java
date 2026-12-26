package me.tinyoverflow.bookbinder.api.settings;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import me.tinyoverflow.bookbinder.internal.JsonFile;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class SettingsFileTest {
    private enum Mode { FIRST, SECOND }

    @TempDir Path folder;
    private Path path;

    @BeforeEach void setUp() { path = folder.resolve("config/mod.json"); }

    private SettingsFile file(String text) throws IOException {
        if (text != null) {
            Files.createDirectories(path.getParent());
            Files.writeString(path, text);
        }
        return new SettingsFile(path);
    }

    @Test void remembersAllKindsOfValues() throws IOException {
        var file = file(null);
        file.toggle("toggle", false).set(true);
        file.number("number", 1).set(5);
        file.text("text", "").set("„Käse“");
        file.choice("mode", Mode.FIRST).set(Mode.SECOND);
        file.choice("range", List.of(16, 32), String::valueOf, 16).set(32);
        file = file(null);
        assertEquals(true, file.toggle("toggle", false).get());
        assertEquals(5, file.number("number", 1).get());
        assertEquals("„Käse“", file.text("text", "").get());
        assertEquals(Mode.SECOND, file.choice("mode", Mode.FIRST).get());
        assertEquals(32, file.choice("range", List.of(16, 32), String::valueOf, 16).get());
    }

    @Test void onlyTheWrongValueGoesBack() throws IOException {
        var file = file("{\"toggle\": \"yes\", \"number\": [1], \"text\": 3, \"mode\": \"THIRD\", \"right\": 7, \"old\": 1}");
        assertEquals(false, file.toggle("toggle", false).get());
        assertEquals(1, file.number("number", 1).get());
        assertEquals("a", file.text("text", "a").get());
        assertEquals(Mode.FIRST, file.choice("mode", Mode.FIRST).get());
        assertEquals(7, file.number("right", 1).get());
        file.toggle("toggle", false).set(true);
        JsonFile.flush();
        assertTrue(Files.readString(path).contains("\"old\": 1"));
    }

    @Test void putsABrokenFileAside() throws IOException {
        assertEquals(1, file("{ broken").number("number", 1).get());
        assertTrue(Files.exists(folder.resolve("config/mod.json.broken")));
    }
}
