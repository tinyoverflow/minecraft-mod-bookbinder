package me.tinyoverflow.bookbinder.internal;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import java.util.HashMap;
import java.util.Map;
import me.tinyoverflow.bookbinder.api.settings.BookbinderSettings;

/** Gives every mod with a chapter a button in Mod Menu. If a mod has its own one, Mod Menu prefers that. */
public final class ModMenuEntry implements ModMenuApi {
    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return parent -> BookbinderSettings.createScreen(parent, "bookbinder");
    }

    @Override
    public Map<String, ConfigScreenFactory<?>> getProvidedConfigScreenFactories() {
        var screens = new HashMap<String, ConfigScreenFactory<?>>();
        for (String mod : BookbinderSettings.getMods()) screens.put(mod, parent -> BookbinderSettings.createScreen(parent, mod));
        return screens;
    }
}
