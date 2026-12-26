package com.terraformersmc.modmenu.gui;

import me.tinyoverflow.bookbinder.api.settings.BookbinderSettings;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Stands in for the list of Mod Menu while that is not installed, and opens the one of this library. */
public class ModsScreen extends Screen {
    private final Screen previous;

    public ModsScreen(Screen previous) {
        super(Component.translatable("bookbinder.mods"));
        this.previous = previous;
    }

    @Override
    protected void init() {
        // Not while this screen is still being opened.
        minecraft.schedule(() -> {
            if (minecraft.gui.screen() == this) minecraft.gui.setScreen(BookbinderSettings.createScreen(previous));
        });
    }
}
