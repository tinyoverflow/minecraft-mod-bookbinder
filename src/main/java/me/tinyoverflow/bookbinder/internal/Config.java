package me.tinyoverflow.bookbinder.internal;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import me.tinyoverflow.bookbinder.api.Design;
import me.tinyoverflow.bookbinder.api.TabSide;
import java.nio.file.Path;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import net.fabricmc.loader.api.FabricLoader;

/** Settings shared by all mods, stored in {@code config/bookbinder.json}. */
public final class Config {
    public static final int DEFAULT_SECONDS = 5;

    /** Loaded on first access, because mods may ask for it before Bookbinder itself has started. */
    private static final class Holder {
        static final Config INSTANCE = new Config(FabricLoader.getInstance().getConfigDir().resolve("bookbinder.json"));
    }

    private final JsonFile file;
    private Design design;
    private ToastPosition toastPosition;
    private int toastSeconds;
    private boolean animations;
    private AllMods allMods;
    private TabSide tabSide;
    private BookHeight bookHeight;
    private PickerPlace filePicker;
    private NoteOpening noteOpening;
    private final Map<String, TabOrder> tabOrders = new HashMap<>();
    private final Set<String> toastsDisabled = new TreeSet<>();
    private boolean updateCheck;
    private boolean updateToast;
    private final Map<String, String> updatesTold = new HashMap<>();

    public Config(Path file) {
        this.file = new JsonFile(file, this::read);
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
        AllMods all = stored.has("allMods") ? parse(AllMods.values(), stored.get("allMods").getAsString()) : null;
        allMods = all == null ? AllMods.AUTOMATIC : all;
        TabSide side = stored.has("tabs") ? parse(TabSide.values(), stored.get("tabs").getAsString()) : null;
        tabSide = side == null ? TabSide.LEFT : side;
        BookHeight height = stored.has("bookHeight") ? parse(BookHeight.values(), stored.get("bookHeight").getAsString()) : null;
        bookHeight = height == null ? BookHeight.AUTOMATIC : height;
        PickerPlace picker = stored.has("filePicker") ? parse(PickerPlace.values(), stored.get("filePicker").getAsString()) : null;
        filePicker = picker == null ? PickerPlace.BOOK : picker;
        NoteOpening opening = stored.has("noteOpening") ? parse(NoteOpening.values(), stored.get("noteOpening").getAsString()) : null;
        noteOpening = opening == null ? NoteOpening.FADE : opening;
        tabOrders.clear();
        if (stored.has("books")) for (var book : stored.getAsJsonObject("books").entrySet()) {
            var order = book.getValue().getAsJsonObject();
            tabOrders.put(book.getKey(), new TabOrder(strings(order, "order"), Set.copyOf(strings(order, "hidden"))));
        }
        toastPosition = ToastPosition.TOP_RIGHT;
        toastSeconds = DEFAULT_SECONDS;
        toastsDisabled.clear();
        if (stored.has("toasts")) readToasts(stored.getAsJsonObject("toasts"));
        JsonObject updates = stored.has("updates") ? stored.getAsJsonObject("updates") : new JsonObject();
        updateCheck = !updates.has("check") || updates.get("check").getAsBoolean();
        updateToast = !updates.has("toast") || updates.get("toast").getAsBoolean();
        updatesTold.clear();
        if (updates.has("told")) for (var mod : updates.getAsJsonObject("told").entrySet()) updatesTold.put(mod.getKey(), mod.getValue().getAsString());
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
        file.get().addProperty("design", design.name());
        file.save();
    }

    /** Whether anything may move, for all mods. */
    public boolean animations() {
        return animations;
    }

    public void setAnimations(boolean animations) {
        this.animations = animations;
        file.get().addProperty("animations", animations);
        file.save();
    }

    /** Whether mods without a chapter are in the table of contents too. */
    public AllMods allMods() {
        return allMods;
    }

    public void setAllMods(AllMods allMods) {
        this.allMods = allMods;
        file.get().addProperty("allMods", allMods.name());
        file.save();
    }

    /** Where the tabs of all books are. */
    public TabSide tabSide() {
        return tabSide;
    }

    public void setTabSide(TabSide side) {
        tabSide = side;
        file.get().addProperty("tabs", side.name());
        file.save();
    }

    public BookHeight bookHeight() {
        return bookHeight;
    }

    public void setBookHeight(BookHeight height) {
        bookHeight = height;
        file.get().addProperty("bookHeight", height.name());
        file.save();
    }

    public NoteOpening noteOpening() {
        return noteOpening;
    }

    public void setNoteOpening(NoteOpening opening) {
        noteOpening = opening;
        file.get().addProperty("noteOpening", opening.name());
        file.save();
    }

    /** Where the player chooses files, for all mods. */
    public PickerPlace filePicker() {
        return filePicker;
    }

    public void setFilePicker(PickerPlace place) {
        filePicker = place;
        file.get().addProperty("filePicker", place.name());
        file.save();
    }

    /** @param book id of the book, null for one that cannot be arranged */
    public TabOrder tabOrder(String book) {
        return tabOrders.getOrDefault(book, TabOrder.NONE);
    }

    /** With {@link TabOrder#NONE} the book is as its mod made it. */
    public void setTabOrder(String book, TabOrder order) {
        JsonObject books = file.part("books");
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
        file.save();
    }

    public ToastPosition toastPosition() {
        return toastPosition;
    }

    public void setToastPosition(ToastPosition position) {
        toastPosition = position;
        file.part("toasts").addProperty("position", position.name());
        file.save();
    }

    /** How long a toast can be read. */
    public int toastSeconds() {
        return toastSeconds;
    }

    public void setToastSeconds(int seconds) {
        toastSeconds = seconds;
        file.part("toasts").addProperty("seconds", seconds);
        file.save();
    }

    public boolean toastsEnabled(String modId) {
        return !toastsDisabled.contains(modId);
    }

    public Set<String> toastsDisabled() {
        return Set.copyOf(toastsDisabled);
    }

    public void setToastsEnabled(String modId, boolean enabled) {
        if (enabled) toastsDisabled.remove(modId);
        else toastsDisabled.add(modId);
        file.part("toasts").add("disabled", strings(toastsDisabled));
        file.save();
    }

    /** Whether GitHub and Modrinth are asked for newer versions. */
    public boolean updateCheck() {
        return updateCheck;
    }

    public void setUpdateCheck(boolean check) {
        updateCheck = check;
        file.part("updates").addProperty("check", check);
        file.save();
    }

    /** Whether there is a toast for a new version. */
    public boolean updateToast() {
        return updateToast;
    }

    public void setUpdateToast(boolean toast) {
        updateToast = toast;
        file.part("updates").addProperty("toast", toast);
        file.save();
    }

    /** The last version of a mod that the player was told about, or null. */
    public String updateTold(String modId) {
        return updatesTold.get(modId);
    }

    public void setUpdateTold(String modId, String version) {
        updatesTold.put(modId, version);
        JsonObject updates = file.part("updates");
        if (!updates.has("told")) updates.add("told", new JsonObject());
        updates.getAsJsonObject("told").addProperty(modId, version);
        file.save();
    }
}
