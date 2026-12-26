package me.tinyoverflow.bookbinder.internal;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import me.tinyoverflow.bookbinder.api.Design;
import me.tinyoverflow.bookbinder.api.TabSide;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Settings shared by all mods, stored in {@code config/bookbinder.json}. */
public final class Config {
    private static final Logger LOGGER = LoggerFactory.getLogger("Bookbinder");
    private static final int DEFAULT_SECONDS = 5;

    /** Loaded on first access, because mods may ask for it before Bookbinder itself has started. */
    private static final class Holder {
        static final Config INSTANCE = new Config(FabricLoader.getInstance().getConfigDir().resolve("bookbinder.json"));
    }

    private final Path file;
    private JsonObject json = new JsonObject();
    private Design design;
    private ToastPosition toastPosition;
    private int toastSeconds;
    private boolean animations;
    private TabSide tabSide;
    private final Map<String, TabOrder> tabOrders = new HashMap<>();
    private final Set<String> toastsDisabled = new TreeSet<>();

    public Config(Path file) {
        this.file = file;
        read(json);
        if (!Files.exists(file)) return;
        try {
            JsonObject stored = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
            read(stored);
            json = stored;
        } catch (IOException | RuntimeException e) {
            LOGGER.error("The settings are not readable, using the defaults: {}", file, e);
            read(json);
            keepBroken();
        }
    }

    public static Config get() {
        return Holder.INSTANCE;
    }

    private static <E extends Enum<E>> E parse(E[] values, String name) {
        for (E value : values) if (value.name().equals(name)) return value;
        return null;
    }

    private void read(JsonObject stored) {
        design = stored.has("design") ? parse(Design.values(), stored.get("design").getAsString()) : null;
        animations = !stored.has("animations") || stored.get("animations").getAsBoolean();
        TabSide side = stored.has("tabs") ? parse(TabSide.values(), stored.get("tabs").getAsString()) : null;
        tabSide = side == null ? TabSide.LEFT : side;
        tabOrders.clear();
        if (stored.has("books")) for (var book : stored.getAsJsonObject("books").entrySet()) {
            var order = book.getValue().getAsJsonObject();
            tabOrders.put(book.getKey(), new TabOrder(strings(order, "order"), Set.copyOf(strings(order, "hidden"))));
        }
        toastPosition = ToastPosition.TOP_RIGHT;
        toastSeconds = DEFAULT_SECONDS;
        toastsDisabled.clear();
        if (stored.has("toasts")) readToasts(stored.getAsJsonObject("toasts"));
    }

    private static List<String> strings(JsonObject json, String name) {
        return json.has(name) ? json.getAsJsonArray(name).asList().stream().map(JsonElement::getAsString).toList() : List.of();
    }

    private static JsonArray strings(Collection<String> values) {
        var array = new JsonArray();
        values.forEach(array::add);
        return array;
    }

    private void readToasts(JsonObject toasts) {
        if (toasts.has("position")) {
            var position = parse(ToastPosition.values(), toasts.get("position").getAsString());
            if (position != null) toastPosition = position;
        }
        if (toasts.has("seconds")) {
            int seconds = toasts.get("seconds").getAsInt();
            if (seconds >= 1 && seconds <= 60) toastSeconds = seconds;
        }
        if (toasts.has("disabled")) for (var mod : toasts.getAsJsonArray("disabled")) toastsDisabled.add(mod.getAsString());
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

    /** Whether anything may move, for all mods. */
    public boolean animations() {
        return animations;
    }

    public void setAnimations(boolean animations) {
        this.animations = animations;
        json.addProperty("animations", animations);
        save();
    }

    /** Where the tabs of all books are. */
    public TabSide tabSide() {
        return tabSide;
    }

    public void setTabSide(TabSide side) {
        tabSide = side;
        json.addProperty("tabs", side.name());
        save();
    }

    /** @param book id of the book, null for one that cannot be arranged */
    public TabOrder tabOrder(String book) {
        return tabOrders.getOrDefault(book, TabOrder.NONE);
    }

    /** With {@link TabOrder#NONE} the book is as its mod made it. */
    public void setTabOrder(String book, TabOrder order) {
        if (!json.has("books")) json.add("books", new JsonObject());
        var books = json.getAsJsonObject("books");
        if (order.equals(TabOrder.NONE)) {
            tabOrders.remove(book);
            books.remove(book);
        } else {
            tabOrders.put(book, order);
            var stored = new JsonObject();
            stored.add("order", strings(order.order()));
            stored.add("hidden", strings(new TreeSet<>(order.hidden())));
            books.add(book, stored);
        }
        save();
    }

    public ToastPosition toastPosition() {
        return toastPosition;
    }

    public void setToastPosition(ToastPosition position) {
        toastPosition = position;
        toasts().addProperty("position", position.name());
        save();
    }

    /** How long a toast can be read. */
    public int toastSeconds() {
        return toastSeconds;
    }

    public void setToastSeconds(int seconds) {
        toastSeconds = seconds;
        toasts().addProperty("seconds", seconds);
        save();
    }

    public boolean toastsEnabled(String modId) {
        return !toastsDisabled.contains(modId);
    }

    public void setToastsEnabled(String modId, boolean enabled) {
        if (enabled) toastsDisabled.remove(modId);
        else toastsDisabled.add(modId);
        toasts().add("disabled", strings(toastsDisabled));
        save();
    }

    private JsonObject toasts() {
        if (!json.has("toasts")) json.add("toasts", new JsonObject());
        return json.getAsJsonObject("toasts");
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
