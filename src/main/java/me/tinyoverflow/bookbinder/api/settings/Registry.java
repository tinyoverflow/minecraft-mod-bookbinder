package me.tinyoverflow.bookbinder.api.settings;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import me.tinyoverflow.bookbinder.api.BookInfo;
import me.tinyoverflow.bookbinder.api.BookbinderMod;
import me.tinyoverflow.bookbinder.internal.Errors;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.resources.Identifier;
import net.fabricmc.loader.api.entrypoint.EntrypointContainer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** All mods with a {@link BookbinderMod}. Its class is only loaded once it is needed. */
final class Registry {
    private static final Logger LOGGER = LoggerFactory.getLogger("Bookbinder");
    private static final Map<String, EntrypointContainer<BookbinderMod>> MODS = new HashMap<>();

    static {
        for (var mod : FabricLoader.getInstance().getEntrypointContainers("bookbinder", BookbinderMod.class)) {
            String id = mod.getProvider().getMetadata().getId();
            if (MODS.putIfAbsent(id, mod) != null) LOGGER.warn("{} has more than one entrypoint for Bookbinder, only the first one is used", id);
        }
    }

    private Registry() {}

    static boolean has(String modId) {
        return MODS.containsKey(modId);
    }

    static Set<String> ids() {
        return new TreeSet<>(MODS.keySet());
    }

    /** Can throw anything, it is the code of the mod. */
    static SettingsChapter create(String modId) {
        SettingsChapter chapter = MODS.get(modId).getEntrypoint().createSettings();
        if (chapter == null) throw new IllegalStateException("createSettings returned null");
        return chapter;
    }

    /** Only books with something to arrange. Leaves out mods that fail. */
    static List<BookInfo> books() {
        var all = new ArrayList<BookInfo>();
        var known = new HashSet<Identifier>();
        for (String id : ids()) {
            try {
                for (BookInfo book : List.copyOf(MODS.get(id).getEntrypoint().getBooks())) {
                    if (!known.add(book.getId())) LOGGER.error("{} names the book {} a second time", id, book.getId());
                    else if (book.getTabs().size() > 1) all.add(book);
                }
            } catch (Throwable e) {
                if (Errors.isFatal(e)) throw e;
                LOGGER.error("{} could not name its books", id, e);
            }
        }
        return all;
    }

    /** Name of a mod, or its id if it is not installed. */
    static String nameOf(String modId) {
        return FabricLoader.getInstance().getModContainer(modId).map(it -> it.getMetadata().getName()).orElse(modId);
    }
}
