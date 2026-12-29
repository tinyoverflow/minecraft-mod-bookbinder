package me.tinyoverflow.bookbinder.internal;

import me.tinyoverflow.bookbinder.internal.selection.SelectionTool;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class BookbinderClient implements ClientModInitializer {
    public static final Logger LOGGER = LoggerFactory.getLogger("Bookbinder");

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath("bookbinder", path);
    }

    static int rgb(int color) {
        return color | 0xff << 24;
    }

    @Override
    public void onInitializeClient() {
        BookClock.animated = () -> Config.get().animations();
        BookClock.unfolds = () -> Config.get().noteOpening() == NoteOpening.UNFOLD;
        Menus.register();
        SelectionTool.register();
        ClientTickEvents.END_CLIENT_TICK.register(client -> JsonFile.tick());
        ClientLifecycleEvents.CLIENT_STARTED.register(client -> Updates.start());
        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> JsonFile.flush());
        ResourceLoader.get(PackType.CLIENT_RESOURCES)
            .registerReloadListener(id("skins"), (ResourceManagerReloadListener) SkinManager::reload);
        ResourceLoader.get(PackType.CLIENT_RESOURCES)
            .registerReloadListener(id("pages"), (ResourceManagerReloadListener) manager -> Reloads.count++);
    }
}
