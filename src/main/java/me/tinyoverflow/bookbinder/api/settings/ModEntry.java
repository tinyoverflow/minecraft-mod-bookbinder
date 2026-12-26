package me.tinyoverflow.bookbinder.api.settings;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.fabricmc.loader.api.metadata.CustomValue;
import net.fabricmc.loader.api.metadata.Person;
import net.minecraft.network.chat.Component;

/**
 * A line in the table of contents.
 *
 * @param version empty for the chapter of the library
 * @param hasChapter whether it can be opened in this book
 * @param isLibrary whether it only helps other mods
 */
record ModEntry(String id, String name, String version, String description, String authors, String license, boolean hasChapter, boolean isLibrary) {
    static final String OWN = "bookbinder";
    private static final Set<String> LIBRARIES = Set.of("java", "fabricloader", "fabric-api", "fabric-language-kotlin", "mixinextras");

    /** The settings for all mods. */
    static ModEntry own() {
        return new ModEntry(OWN, Component.translatable("bookbinder.settings.own").getString(), "", Component.translatable("bookbinder.settings.own.description").getString(), "", "", true, false);
    }

    static ModEntry of(ModContainer mod, boolean hasChapter) {
        var data = mod.getMetadata();
        return new ModEntry(data.getId(), data.getName(), data.getVersion().getFriendlyString(), data.getDescription(),
            data.getAuthors().stream().map(Person::getName).collect(Collectors.joining(", ")), String.join(", ", data.getLicense()), hasChapter, !hasChapter && isLibrary(mod));
    }

    static ModEntry of(String id) {
        return id.equals(OWN) ? own() : of(FabricLoader.getInstance().getModContainer(id).orElseThrow(), true);
    }

    /** @param all also mods without a chapter */
    static List<ModEntry> list(boolean all) {
        var mods = new ArrayList<ModEntry>();
        mods.add(own());
        for (String id : Registry.ids()) mods.add(of(id));
        if (all) for (ModContainer mod : FabricLoader.getInstance().getAllMods()) {
            String id = mod.getMetadata().getId();
            if (!id.equals(OWN) && !Registry.has(id)) mods.add(of(mod, false));
        }
        return sort(mods);
    }

    /** Players have not chosen what is inside of other mods. The rest are marks that Mod Menu knows too. */
    private static boolean isLibrary(ModContainer mod) {
        var data = mod.getMetadata();
        if (mod.getContainingMod().isPresent() || LIBRARIES.contains(data.getId()) || data.containsCustomValue("fabric-api:module-lifecycle")) return true;
        var menu = data.getCustomValue("modmenu");
        if (menu == null || menu.getType() != CustomValue.CvType.OBJECT) return false;
        var badges = menu.getAsObject().get("badges");
        if (badges == null || badges.getType() != CustomValue.CvType.ARRAY) return false;
        for (CustomValue badge : badges.getAsArray()) if (badge.getType() == CustomValue.CvType.STRING && badge.getAsString().equals("library")) return true;
        return false;
    }

    /** The own chapter first, then all with a chapter, then the others. */
    static List<ModEntry> sort(List<ModEntry> mods) {
        return mods.stream().sorted(Comparator.<ModEntry, Integer>comparing(it -> it.id.equals(OWN) ? 0 : it.hasChapter ? 1 : 2)
            .thenComparing(it -> it.name.toLowerCase(Locale.ROOT)).thenComparing(ModEntry::id)).toList();
    }
}
