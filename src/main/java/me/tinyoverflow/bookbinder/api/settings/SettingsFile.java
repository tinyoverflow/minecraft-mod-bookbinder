package me.tinyoverflow.bookbinder.api.settings;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import me.tinyoverflow.bookbinder.internal.JsonFile;
import net.fabricmc.loader.api.FabricLoader;

/**
 * Stores the settings of your mod in {@code config/<mod-id>.json}. Changes apply immediately and are saved shortly after.
 * If something in the file is wrong, only that value goes back to its default. If nothing in it is readable, the file is put aside.
 */
public final class SettingsFile {
    private static final Map<String, SettingsFile> ALL = new ConcurrentHashMap<>();

    private final JsonFile file;

    SettingsFile(Path path) {
        file = new JsonFile(path, json -> {});
    }

    /** Always the same one for the same mod. */
    public static SettingsFile of(String modId) {
        return ALL.computeIfAbsent(modId, it -> new SettingsFile(FabricLoader.getInstance().getConfigDir().resolve(it + ".json")));
    }

    public SettingValue<Boolean> toggle(String name, boolean defaultValue) {
        return value(name, defaultValue, it -> primitive(it).isBoolean() ? it.getAsBoolean() : null, JsonPrimitive::new);
    }

    public SettingValue<Integer> number(String name, int defaultValue) {
        return value(name, defaultValue, it -> primitive(it).isNumber() ? it.getAsInt() : null, JsonPrimitive::new);
    }

    public SettingValue<String> text(String name, String defaultValue) {
        return value(name, defaultValue, it -> primitive(it).isString() ? it.getAsString() : null, JsonPrimitive::new);
    }

    /** Stored with the name in your code, so do not rename the constants later. */
    public <E extends Enum<E>> SettingValue<E> choice(String name, E defaultValue) {
        return choice(name, List.of(defaultValue.getDeclaringClass().getEnumConstants()), E::name, defaultValue);
    }

    /** @param key what is stored for a value */
    public <T> SettingValue<T> choice(String name, List<T> values, Function<T, String> key, T defaultValue) {
        var all = List.copyOf(values);
        return value(name, defaultValue, it -> all.stream().filter(value -> key.apply(value).equals(it.getAsString())).findFirst().orElse(null), it -> new JsonPrimitive(key.apply(it)));
    }

    private static JsonPrimitive primitive(JsonElement element) {
        return element.getAsJsonPrimitive();
    }

    /** @param read null or an exception for something wrong */
    private <T> SettingValue<T> value(String name, T defaultValue, Function<JsonElement, T> read, Function<T, JsonPrimitive> write) {
        return SettingValue.of(defaultValue, () -> {
            JsonElement stored = file.get().get(name);
            if (stored == null) return defaultValue;
            try {
                T value = read.apply(stored);
                return value == null ? defaultValue : value;
            } catch (RuntimeException e) {
                return defaultValue;
            }
        }, value -> {
            JsonObject json = file.get();
            json.add(name, write.apply(value));
            file.save();
        });
    }
}
