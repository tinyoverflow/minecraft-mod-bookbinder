package me.tinyoverflow.bookbinder.internal;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.function.Consumer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** A file with settings. Values it does not know stay in it, and if it is not readable, it is put aside. */
public final class JsonFile {
    private static final Logger LOGGER = LoggerFactory.getLogger("Bookbinder");

    private final Path file;
    private JsonObject json = new JsonObject();

    /** @param read takes over the values and may throw. It is then called again with nothing in it, for the defaults */
    public JsonFile(Path file, Consumer<JsonObject> read) {
        this.file = file;
        read.accept(json);
        if (!Files.exists(file)) return;
        try {
            JsonObject stored = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
            read.accept(stored);
            json = stored;
        } catch (IOException | RuntimeException e) {
            LOGGER.error("The settings are not readable, using the defaults: {}", file, e);
            read.accept(json);
            keepBroken();
        }
    }

    /** What stands in the file. Call {@link #save} after a change. */
    public JsonObject get() {
        return json;
    }

    /** A part of it, created if it is missing. */
    public JsonObject part(String name) {
        if (!json.has(name)) json.add(name, new JsonObject());
        return json.getAsJsonObject(name);
    }

    /** Never leaves half a file behind, not even if the game crashes. */
    public void save() {
        Path next = file.resolveSibling(file.getFileName() + ".new");
        try {
            Files.createDirectories(file.getParent());
            Files.writeString(next, new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create().toJson(json));
            Files.move(next, file, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            LOGGER.error("The settings could not be saved: {}", file, e);
        }
    }

    private void keepBroken() {
        try {
            Files.move(file, file.resolveSibling(file.getFileName() + ".broken"), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            LOGGER.error("The settings file could not be renamed: {}", file, e);
        }
    }
}
