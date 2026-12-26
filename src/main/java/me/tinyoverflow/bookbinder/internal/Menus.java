package me.tinyoverflow.bookbinder.internal;

import com.mojang.blaze3d.platform.InputConstants;
import me.tinyoverflow.bookbinder.api.Area;
import me.tinyoverflow.bookbinder.api.settings.BookbinderSettings;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.SpriteIconButton;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;

/** Ways to the settings that belong to no mod: a key and a button in the menus. */
final class Menus {
    private Menus() {}

    static void register() {
        // Without a key at first, so it cannot collide with anything.
        var mapping = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.bookbinder.settings", InputConstants.UNKNOWN.getValue(), KeyMapping.Category.MISC));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (mapping.consumeClick()) if (client.gui.screen() == null) client.gui.setScreen(BookbinderSettings.createScreen(null));
        });
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            boolean menu = screen instanceof TitleScreen || screen instanceof PauseScreen pause && pause.showsPauseMenu();
            if (menu && Config.get().allMods().isActive()) addButton(screen, width);
        });
    }

    private static void addButton(Screen screen, int width) {
        var widgets = Screens.getWidgets(screen);
        Area place = MenuPlace.find(widgets.stream().filter(it -> it.visible).map(it -> new Area(it.getX(), it.getY(), it.getWidth(), it.getHeight())).toList(), width);
        var button = SpriteIconButton.builder(Component.translatable("bookbinder.mods"), it -> Minecraft.getInstance().gui.setScreen(BookbinderSettings.createScreen(screen)), true)
            .width(place.w()).sprite(BookbinderClient.id("menu/mods"), 15, 15).withTootip().build();
        button.setPosition(place.x(), place.y());
        widgets.add(button);
    }
}
