package me.tinyoverflow.bookbinder.internal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import me.tinyoverflow.bookbinder.api.Design;
import me.tinyoverflow.bookbinder.api.TabSide;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ConfigTest {
    @TempDir Path folder;
    private Path file;

    @BeforeEach void setUp() { file = folder.resolve("config/bookbinder.json"); }

    private void write(String text) throws IOException {
        Files.createDirectories(file.getParent());
        Files.writeString(file, text);
    }

    @Test void startsWithTheDefaults() {
        var config = new Config(file);
        assertEquals(Design.LIGHT, config.design());
        assertFalse(config.hasDesign());
    }

    @Test void remembersTheDesign() {
        new Config(file).setDesign(Design.DARK);
        var config = new Config(file);
        assertEquals(Design.DARK, config.design());
        assertTrue(config.hasDesign());
    }

    @Test void remembersTheAnimations() {
        assertTrue(new Config(file).animations());
        new Config(file).setAnimations(false);
        assertFalse(new Config(file).animations());
    }

    @Test void ignoresAnUnknownDesign() throws IOException {
        write("{\"design\": \"GOLD\"}");
        var config = new Config(file);
        assertEquals(Design.LIGHT, config.design());
        assertFalse(config.hasDesign());
    }

    /** Mods can bring different versions of the library, a newer one may have stored more. */
    @Test void keepsValuesItDoesNotKnow() throws IOException {
        write("{\"later\": 3}");
        new Config(file).setDesign(Design.PACK);
        JsonFile.flush();
        assertTrue(Files.readString(file).contains("\"later\": 3"));
    }

    @Test void putsABrokenFileAside() throws IOException {
        write("{ broken");
        var config = new Config(file);
        assertEquals(Design.LIGHT, config.design());
        assertFalse(config.hasDesign());
        assertFalse(Files.exists(file));
        assertEquals("{ broken", Files.readString(file.resolveSibling("bookbinder.json.broken")));
    }

    @Test void worksWithoutWriteAccess() throws IOException {
        Files.writeString(folder.resolve("config"), "a file instead of a folder");
        var config = new Config(file);
        config.setDesign(Design.DARK);
        assertEquals(Design.DARK, config.design());
    }

    @Test void startsWithTheDefaultsForToasts() {
        var config = new Config(file);
        assertEquals(ToastPosition.TOP_RIGHT, config.toastPosition());
        assertEquals(5, config.toastSeconds());
        assertTrue(config.toastsEnabled("a"));
    }

    @Test void remembersTheToasts() throws IOException {
        write("{\"toasts\": {\"later\": 3}}");
        var config = new Config(file);
        config.setDesign(Design.DARK);
        config.setToastPosition(ToastPosition.BOTTOM);
        config.setToastSeconds(8);
        config.setToastsEnabled("a", false);
        config.setToastsEnabled("b", false);
        config.setToastsEnabled("b", true);

        config = new Config(file);
        assertEquals(Design.DARK, config.design());
        assertEquals(ToastPosition.BOTTOM, config.toastPosition());
        assertEquals(8, config.toastSeconds());
        assertFalse(config.toastsEnabled("a"));
        assertTrue(config.toastsEnabled("b"));
        assertTrue(Files.readString(file).contains("\"later\": 3"));
    }

    @Test void ignoresUnknownValuesForToasts() throws IOException {
        write("{\"toasts\": {\"position\": \"SIDEWAYS\", \"seconds\": 0, \"disabled\": [\"a\"]}}");
        var config = new Config(file);
        assertEquals(ToastPosition.TOP_RIGHT, config.toastPosition());
        assertEquals(5, config.toastSeconds());
        assertFalse(config.toastsEnabled("a"));
        assertTrue(Files.exists(file));
    }

    @Test void putsBrokenToastsAside() throws IOException {
        write("{\"design\": \"DARK\", \"toasts\": {\"seconds\": 8, \"disabled\": 3}}");
        var config = new Config(file);
        assertEquals(5, config.toastSeconds());
        // All or nothing, otherwise the design would be lost with the next change
        assertEquals(Design.LIGHT, config.design());
        assertFalse(Files.exists(file));
    }

    @Test void remembersTheTabs() {
        var config = new Config(file);
        assertEquals(TabSide.LEFT, config.tabSide());
        assertEquals(TabOrder.NONE, config.tabOrder("mod:book"));
        assertEquals(TabOrder.NONE, config.tabOrder(null));
        config.setTabSide(TabSide.TOP);
        var order = new TabOrder(List.of("b", "a"), Set.of("a"));
        config.setTabOrder("mod:book", order);
        config = new Config(file);
        assertEquals(TabSide.TOP, config.tabSide());
        assertEquals(order, config.tabOrder("mod:book"));
        config.setTabOrder("mod:book", TabOrder.NONE);
        assertEquals(TabOrder.NONE, new Config(file).tabOrder("mod:book"));
    }
}
