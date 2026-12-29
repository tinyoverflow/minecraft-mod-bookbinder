package me.tinyoverflow.bookbinder.internal.files;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class FilesTest {
    @TempDir
    Path home;

    private Path folder(String name) throws IOException { return Files.createDirectories(home.resolve(name)); }

    @Test
    void linuxNamesItsFoldersInEveryLanguage() throws IOException {
        Files.writeString(folder(".config").resolve("user-dirs.dirs"), "# Folders\nXDG_DOWNLOAD_DIR=\"$HOME/Hämtningar\"\nXDG_DESKTOP_DIR=\"$HOME/\"\nnonsense\n");
        var named = Places.userFolders(home, home.resolve(".config"));
        assertEquals(Map.of("DOWNLOAD", home.resolve("Hämtningar"), "DESKTOP", home), named);
        folder("Hämtningar");
        folder("Downloads");
        folder("game");
        var places = Places.find(home, named, home.resolve("game"), List.of(home.getRoot()));
        assertEquals(List.of(home.resolve("Hämtningar"), home.resolve("game"), home, home.getRoot()), places.stream().map(Places.Place::path).toList());
    }

    @Test
    void theInnermostPlaceIsTaken() throws IOException {
        folder("Downloads/New");
        var places = Places.find(home, Map.of(), home.resolve("missing"), List.of(home.getRoot()));
        assertEquals("downloads", Places.around(places, home.resolve("Downloads/New")).key());
        assertEquals("home", Places.around(places, home.resolve("Other")).key());
        assertEquals(home.getRoot(), Places.around(places, home.getParent()).path());
        assertNull(Places.around(List.of(), home));
    }

    @Test
    void looksIntoFoldersInTheBackground() throws IOException {
        folder("Towns");
        Files.writeString(home.resolve("house.schem"), "?");
        var waiting = new HashSet<Runnable>();
        var folders = new Folders(waiting::add);
        assertNull(folders.get(home));
        assertFalse(folders.update());
        waiting.forEach(Runnable::run);
        assertTrue(folders.update());
        assertEquals(List.of("Towns", "house.schem"), folders.get(home).files().stream().map(Folders.File::name).sorted().toList());
        waiting.clear();
        folders.look(home);
        waiting.forEach(Runnable::run);
        assertFalse(folders.update(), "Nothing has changed");
        assertFalse(Folders.read(home.resolve("missing")).readable());
    }
}
