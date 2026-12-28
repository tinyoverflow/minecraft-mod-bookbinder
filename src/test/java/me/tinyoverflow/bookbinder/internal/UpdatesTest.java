package me.tinyoverflow.bookbinder.internal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import me.tinyoverflow.bookbinder.api.UpdateSource;
import net.fabricmc.loader.api.SemanticVersion;
import net.fabricmc.loader.api.Version;
import net.fabricmc.loader.api.VersionParsingException;
import org.junit.jupiter.api.Test;

class UpdatesTest {
    private static JsonObject release(String tag, boolean beta) {
        var release = new JsonObject();
        release.addProperty("tag_name", tag);
        release.addProperty("prerelease", beta);
        release.addProperty("draft", false);
        return release;
    }

    /** The tag of the newest one. */
    private static String newest(String installed, JsonObject... releases) throws VersionParsingException {
        var all = new JsonArray();
        for (JsonObject it : releases) all.add(it);
        var newer = Updates.newer(all, SemanticVersion.parse(installed));
        return newer.isEmpty() ? null : newer.getFirst().tag();
    }

    private static String newest(String installed, String... tags) throws VersionParsingException {
        var all = new JsonObject[tags.length];
        for (int i = 0; i < tags.length; i++) all[i] = release(tags[i], false);
        return newest(installed, all);
    }

    @Test
    void theHighestVersionCounts() throws VersionParsingException {
        assertEquals("v1.10.0", newest("1.2.0", "v1.9.0", "v1.10.0", "v1.3.0"));
        assertEquals("1.3.0", newest("1.2.0", "1.3.0", "nightly", "v1.3.0/../.."));
        assertNull(newest("1.2.0", "v1.2.0", "v1.1.9"));
        // Commits after a tag are not older than the tag.
        assertNull(newest("0.2.0+3.g1a2b3c4", "v0.2.0"));
    }

    @Test
    void betasAreForThoseWhoHaveOne() throws VersionParsingException {
        assertNull(newest("1.2.0", release("v1.3.0-RC", true)));
        assertEquals("v0.3.0", newest("0.2.0", release("v0.3.0", true)));
        assertEquals("v1.3.0", newest("1.3.0-RC", release("v1.3.0", false)));
    }

    private static boolean isFor(String mod, String game) throws VersionParsingException {
        return Updates.isFor(JsonParser.parseString(mod), Version.parse(game));
    }

    @Test
    void anotherMinecraftDoesNotCount() throws VersionParsingException {
        assertTrue(isFor("{'depends': {'minecraft': '~26.3'}}", "26.3"));
        assertTrue(isFor("{'depends': {'minecraft': '~26.3'}}", "26.3.1"));
        assertFalse(isFor("{'depends': {'minecraft': '~26.4'}}", "26.3"));
        assertTrue(isFor("{'depends': {'minecraft': ['26.2', '26.3']}}", "26.3"));
        assertTrue(isFor("{'depends': {'minecraft': '>=26.2 <26.4'}}", "26.3"));
    }

    @Test
    void whoDoesNotSayItIsLeftOut() throws VersionParsingException {
        assertFalse(isFor("{'depends': {'minecraft': '${minecraft}'}}", "26.3"));
        assertFalse(isFor("{'depends': {}}", "26.3"));
        assertFalse(isFor("{}", "26.3"));
        assertFalse(isFor("[]", "26.3"));
    }

    @Test
    void modrinthNeedsTheSameVersion() throws VersionParsingException {
        var versions = JsonParser.parseString("[{'id': 'abc', 'version_number': '0.2.0'}, {'id': 'def', 'version_number': '0.3.0'}, {'id': 'a/b', 'version_number': '0.4.0'}]").getAsJsonArray();
        assertEquals("def", Updates.find(versions, SemanticVersion.parse("0.3.0")));
        assertNull(Updates.find(versions, SemanticVersion.parse("0.3.1")));
        assertNull(Updates.find(versions, SemanticVersion.parse("0.4.0")));
    }

    @Test
    void onlyOwnerAndNameOfARepository() {
        assertEquals("someone/a-mod.js", UpdateSource.github("someone/a-mod.js").withModrinth("abc").withMetadata("a.json").getRepository());
        for (String it : new String[] {"", "a-mod", "someone/", "someone/a-mod/issues", "someone/..", "../a-mod", "someone/a?b", "https://github.com/someone/a-mod"})
            assertThrows(IllegalArgumentException.class, () -> UpdateSource.github(it), it);
    }

    @Test
    void onlyPathsInsideOfARepository() {
        assertEquals("src/main/resources/fabric.mod.json", UpdateSource.github("someone/a-mod").getMetadata());
        assertEquals("fabric/src/fabric.mod.json", UpdateSource.github("someone/a-mod").withMetadata("fabric/src/fabric.mod.json").withModrinth("abc").getMetadata());
        for (String it : new String[] {"", "/fabric.mod.json", "../fabric.mod.json", "a/../../b", "a//b", "a?b", "https://example.com/a"})
            assertThrows(IllegalArgumentException.class, () -> UpdateSource.github("someone/a-mod").withMetadata(it), it);
        assertThrows(IllegalArgumentException.class, () -> UpdateSource.github("someone/a-mod").withModrinth("a/b"));
    }
}
