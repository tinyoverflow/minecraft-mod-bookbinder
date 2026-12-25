package io.github.tinyoverflow.bookbinder.internal;

import io.github.tinyoverflow.bookbinder.api.BookSkin;
import io.github.tinyoverflow.bookbinder.api.Design;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.resources.ResourceManager;

/** Holds the designs and measures the resource pack again after every change. */
public final class SkinManager {
    private static final BookSkin LIGHT = new PaperSkin("light");
    private static final BookSkin DARK = new PaperSkin("dark");
    private static BookSkin pack;
    private static boolean serverOverride;

    private SkinManager() {}

    public static BookSkin active(Design design) {
        return switch (design) {
            case LIGHT -> LIGHT;
            case DARK -> DARK;
            case PACK -> pack == null || serverOverride ? LIGHT : pack;
        };
    }

    public static boolean isServerOverride() {
        return serverOverride;
    }

    public static void reload(ResourceManager manager) {
        serverOverride = PackSkin.TEXTURES.stream().anyMatch(texture -> manager.getResource(texture)
            .map(it -> it.source().location().source())
            .filter(it -> it == PackSource.SERVER || it == PackSource.WORLD)
            .isPresent());
        try {
            pack = new PackSkin(manager);
        } catch (Exception e) {
            // Includes invalid metadata: an exception while reloading would make Minecraft deselect all packs.
            BookbinderClient.LOGGER.warn("The GUI textures of the resource pack are not readable, using the light book", e);
            pack = null;
        }
    }
}
