package me.tinyoverflow.bookbinder.internal;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class BookbinderClient implements ClientModInitializer {
    static final Logger LOGGER = LoggerFactory.getLogger("Bookbinder");

    static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath("bookbinder", path);
    }

    static int rgb(int color) {
        return color | 0xff << 24;
    }

    @Override
    public void onInitializeClient() {
        BookClock.animated = () -> Config.get().animations();
        Menus.register();
        ResourceLoader.get(PackType.CLIENT_RESOURCES)
            .registerReloadListener(id("skins"), (ResourceManagerReloadListener) SkinManager::reload);
        ResourceLoader.get(PackType.CLIENT_RESOURCES)
            .registerReloadListener(id("pages"), (ResourceManagerReloadListener) manager -> Reloads.count++);
    }
}
