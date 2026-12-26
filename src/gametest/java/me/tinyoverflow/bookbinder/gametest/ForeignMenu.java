package me.tinyoverflow.bookbinder.gametest;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import java.util.Map;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Settings of mods without a chapter, as they are described for Mod Menu. */
public final class ForeignMenu implements ModMenuApi {
    public static final class ForeignScreen extends Screen {
        final Screen parent;

        private ForeignScreen(Screen parent) {
            super(Component.literal("Foreign settings"));
            this.parent = parent;
        }

        @Override
        public void onClose() {
            minecraft.gui.setScreen(parent);
        }
    }

    @Override
    public Map<String, ConfigScreenFactory<?>> getProvidedConfigScreenFactories() {
        return Map.of("minecraft", ForeignScreen::new, "fabricloader", parent -> { throw new IllegalStateException("Broken on purpose: foreign"); });
    }
}
