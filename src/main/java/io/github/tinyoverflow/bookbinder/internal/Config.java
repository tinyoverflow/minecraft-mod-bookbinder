package io.github.tinyoverflow.bookbinder.internal;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.tinyoverflow.bookbinder.api.Design;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Settings shared by all mods, stored in {@code config/bookbinder.json}. */
public final class Config {
    private static final Logger LOGGER = LoggerFactory.getLogger("Bookbinder");

    /** Loaded on first access, because mods may ask for it before Bookbinder itself has started. */
    private static final class Holder {
        static final Config INSTANCE = new Config(FabricLoader.getInstance().getConfigDir().resolve("bookbinder.json"));
    }

    private final Path file;
    private JsonObject json = new JsonObject();
    private Design design;

    public Config(Path file) {
        this.file = file;
        if (!Files.exists(file)) return;
        try {
            JsonObject stored = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
            design = stored.has("design") ? parse(stored.get("design").getAsString()) : null;
            json = stored;
        } catch (IOException | RuntimeException e) {
            LOGGER.error("The settings are not readable, using the defaults: {}", file, e);
            keepBroken();
        }
    }

    public static Config get() {
        return Holder.INSTANCE;
    }

    private static Design parse(String name) {
        for (Design design : Design.values()) if (design.name().equals(name)) return design;
        return null;
    }

    public Design design() {
        return design == null ? Design.LIGHT : design;
    }

    /** Whether a design was stored or chosen. */
    public boolean hasDesign() {
        return design != null;
    }

    public void setDesign(Design design) {
        this.design = design;
        json.addProperty("design", design.name());
        save();
    }

    private void save() {
        try {
            Files.createDirectories(file.getParent());
            Files.writeString(file, new GsonBuilder().setPrettyPrinting().create().toJson(json));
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
