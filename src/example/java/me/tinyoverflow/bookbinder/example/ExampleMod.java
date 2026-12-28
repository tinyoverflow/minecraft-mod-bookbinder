package me.tinyoverflow.bookbinder.example;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.function.Consumer;
import java.util.function.Supplier;
import me.tinyoverflow.bookbinder.api.BookToast;
import me.tinyoverflow.bookbinder.api.Toasts;
import me.tinyoverflow.bookbinder.api.selection.Selection;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Try it with {@code ./gradlew runExample}: in a world, B opens the book with every widget, N the one with the stock and M the one with notes. V selects blocks in the world. */
public final class ExampleMod implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        open("key.bookbinder-example.widgets", InputConstants.KEY_B, ExampleBook::new);
        open("key.bookbinder-example.stock", InputConstants.KEY_N, StockBook::new);
        open("key.bookbinder-example.notes", InputConstants.KEY_M, NoteBook::new);
        key("key.bookbinder-example.selection", InputConstants.KEY_V, ExampleMod::select);
    }

    /** Up to 64 blocks in each direction, and the toast says how large it is. */
    private static void select(Minecraft client) {
        Selection.of(Component.translatable("bookbinder-example.selection"))
            .allow(box -> box.width() <= 64 && box.height() <= 64 && box.depth() <= 64)
            .onDone(box -> Toasts.show(BookToast.of("bookbinder-example", Component.translatable("bookbinder-example.selection"))
                .text(Component.literal(box.width() + " × " + box.height() + " × " + box.depth()))))
            .start();
    }

    private static void open(String name, int key, Supplier<Screen> book) {
        key(name, key, client -> client.gui.setScreen(book.get()));
    }

    private static void key(String name, int key, Consumer<Minecraft> action) {
        var mapping = KeyMappingHelper.registerKeyMapping(new KeyMapping(name, key, KeyMapping.Category.INVENTORY));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (mapping.consumeClick()) if (client.player != null) action.accept(client);
        });
    }
}
