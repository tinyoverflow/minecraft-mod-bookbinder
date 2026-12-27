package me.tinyoverflow.bookbinder.gametest;

import static me.tinyoverflow.bookbinder.gametest.SkinGameTest.check;

import me.tinyoverflow.bookbinder.api.BookToast;
import me.tinyoverflow.bookbinder.api.Design;
import me.tinyoverflow.bookbinder.api.Skins;
import me.tinyoverflow.bookbinder.api.Toasts;
import me.tinyoverflow.bookbinder.api.widget.ItemPicker;
import me.tinyoverflow.bookbinder.internal.BookHeight;
import me.tinyoverflow.bookbinder.internal.Config;
import me.tinyoverflow.bookbinder.internal.ToastOverlay;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Items;

/** What has to work before a world was joined for the first time, when Minecraft does not know its items yet. Has to be the first test. */
public class StartGameTest implements ClientModInitializer, FabricClientGameTest {
    private static final String MOD = "bookbinder-gametest";

    @Override
    public void onInitializeClient() {
        // Only needed if a mod had its own choice of design before. Otherwise it is left to the player.
        Skins.adoptDesign(Design.DARK);
        Toasts.show(BookToast.of(MOD, Component.literal("From the start")).icon(Items.BELL).id("start").stay());
    }

    @Override
    public void runTest(ClientGameTestContext context) {
        context.runOnClient(client -> Config.get().setBookHeight(BookHeight.COMPACT));
        context.waitFor(client -> !ToastOverlay.get().visible().isEmpty());
        context.runOnClient(client -> check(ToastOverlay.get().visible().getFirst().height() >= 22, "The font was not ready"));
        Toasts.close(MOD, "start");
        context.waitFor(client -> ToastOverlay.get().visible().isEmpty());

        context.setScreen(WidgetBook::new);
        context.runOnClient(client -> {
            var book = (WidgetBook) client.gui.screen();
            book.item.getOverlay().open();
            check(((ItemPicker) book.item.getOverlay().getChildren().getFirst()).getFound().isEmpty(), "Found items without a world");
        });
        context.waitTicks(5);
        context.takeScreenshot("items-unknown");
        context.setScreen(TitleScreen::new);
    }
}
