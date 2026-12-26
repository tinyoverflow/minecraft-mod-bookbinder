package me.tinyoverflow.bookbinder.example;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.function.Supplier;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.screens.Screen;

/** Try it with {@code ./gradlew runExample}: in a world, B opens the book with every widget, N the one with the stock and M the one with notes. */
public final class ExampleMod implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        open("key.bookbinder-example.widgets", InputConstants.KEY_B, ExampleBook::new);
        open("key.bookbinder-example.stock", InputConstants.KEY_N, StockBook::new);
        open("key.bookbinder-example.notes", InputConstants.KEY_M, NoteBook::new);
    }

    private static void open(String name, int key, Supplier<Screen> book) {
        var mapping = KeyMappingHelper.registerKeyMapping(new KeyMapping(name, key, KeyMapping.Category.INVENTORY));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (mapping.consumeClick()) client.gui.setScreen(book.get());
        });
    }
}
