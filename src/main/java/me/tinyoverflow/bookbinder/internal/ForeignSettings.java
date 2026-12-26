package me.tinyoverflow.bookbinder.internal;

import com.terraformersmc.modmenu.ModMenu;
import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import com.terraformersmc.modmenu.util.NullScreenFactory;
import java.io.IOException;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.impl.launch.FabricLauncherBase;
import net.minecraft.client.gui.screens.Screen;

/**
 * The settings of mods that know nothing of this library. They describe them for Mod Menu. If it is not installed, a copy of its interface,
 * and nothing else of it, makes them available. With Mod Menu the copy is never loaded.
 */
public final class ForeignSettings {
    private static final String INTERFACE = "/META-INF/bookbinder/modmenu-api.jar";
    private static final boolean INSTALLED = FabricLoader.getInstance().isModLoaded("modmenu");
    private static Boolean available;

    private ForeignSettings() {}

    private static boolean isAvailable() {
        if (available == null) available = INSTALLED || addInterface();
        return available;
    }

    /** Uses the inside of Fabric Loader, so everything can go wrong here. */
    private static boolean addInterface() {
        try (var stream = ForeignSettings.class.getResourceAsStream(INTERFACE)) {
            if (stream == null) throw new IOException(INTERFACE + " is missing");
            byte[] content = stream.readAllBytes();
            // Always the same file, because Windows cannot delete it while the game is running, and another game may be using it.
            var file = FabricLoader.getInstance().getGameDir().resolve(".cache/bookbinder/modmenu-api.jar");
            if (!Files.exists(file) || !Arrays.equals(Files.readAllBytes(file), content)) {
                Files.createDirectories(file.getParent());
                Files.write(file, content);
            }
            FabricLauncherBase.getLauncher().addToClassPath(file, "com.terraformersmc.modmenu.");
            Class.forName("com.terraformersmc.modmenu.api.ModMenuApi", false, ForeignSettings.class.getClassLoader());
            return true;
        } catch (IOException | ReflectiveOperationException | RuntimeException | LinkageError e) {
            BookbinderClient.LOGGER.warn("Settings of other mods are only available with Mod Menu", e);
            return false;
        }
    }

    /** Separate, because its classes are missing until the interface is there. */
    private static final class Screens {
        private static final Map<String, ConfigScreenFactory<?>> OWN = new HashMap<>();
        private static final Map<String, ConfigScreenFactory<?>> PROVIDED = new HashMap<>();

        static {
            for (var mod : FabricLoader.getInstance().getEntrypointContainers("modmenu", ModMenuApi.class)) {
                String id = mod.getProvider().getMetadata().getId();
                try {
                    ModMenuApi api = mod.getEntrypoint();
                    ConfigScreenFactory<?> own = api.getModConfigScreenFactory();
                    if (own != null && !(own instanceof NullScreenFactory<?>)) OWN.put(id, own);
                    api.getProvidedConfigScreenFactories().forEach(PROVIDED::putIfAbsent);
                } catch (Throwable e) {
                    if (Errors.isFatal(e)) throw e;
                    BookbinderClient.LOGGER.warn("The settings of {} are not available", id, e);
                }
            }
        }

        private static ConfigScreenFactory<?> of(String modId) {
            return OWN.getOrDefault(modId, PROVIDED.get(modId));
        }
    }

    /** With Mod Menu itself, which knows more, for example what a player has hidden. */
    private static final class Installed {
        private static boolean has(String modId) { return ModMenu.hasConfigScreen(modId); }
        private static Screen create(String modId, Screen parent) { return ModMenu.getConfigScreen(modId, parent); }
    }

    public static boolean has(String modId) {
        try {
            return isAvailable() && (INSTALLED ? Installed.has(modId) : Screens.of(modId) != null);
        } catch (Throwable e) {
            if (Errors.isFatal(e)) throw e;
            BookbinderClient.LOGGER.error("The settings of {} are not available", modId, e);
            return false;
        }
    }

    /** Whether it has settings that can only be opened with Mod Menu. */
    public static boolean needsModMenu(String modId) {
        return !isAvailable() && FabricLoader.getInstance().getEntrypointContainers("modmenu", Object.class).stream()
            .anyMatch(it -> it.getProvider().getMetadata().getId().equals(modId));
    }

    /** Null if the mod fails. */
    public static Screen create(String modId, Screen parent) {
        try {
            return INSTALLED ? Installed.create(modId, parent) : Screens.of(modId).create(parent);
        } catch (Throwable e) {
            if (Errors.isFatal(e)) throw e;
            BookbinderClient.LOGGER.error("The settings of {} have failed", modId, e);
            return null;
        }
    }
}
