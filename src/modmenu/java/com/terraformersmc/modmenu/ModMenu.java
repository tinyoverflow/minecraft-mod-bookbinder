package com.terraformersmc.modmenu;

import net.minecraft.network.chat.Component;

/** Stands in for the class of Mod Menu while that is not installed. Its interface does not load without it. */
public final class ModMenu {
    private ModMenu() {}

    public static Component createModsButtonText(boolean title) {
        return Component.translatable("bookbinder.mods");
    }
}
