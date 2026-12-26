package me.tinyoverflow.bookbinder.internal;

import net.fabricmc.loader.api.FabricLoader;

/** Whether the table of contents has all installed mods and the menus have a button for it. */
public enum AllMods {
    AUTOMATIC, ALWAYS, NEVER;

    /** Two lists of mods would be too many. */
    public boolean isActive() {
        return this == ALWAYS || this == AUTOMATIC && !FabricLoader.getInstance().isModLoaded("modmenu");
    }
}
