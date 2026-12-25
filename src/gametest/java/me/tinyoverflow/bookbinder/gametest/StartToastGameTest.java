package me.tinyoverflow.bookbinder.gametest;

import static me.tinyoverflow.bookbinder.gametest.SkinGameTest.check;

import me.tinyoverflow.bookbinder.api.BookToast;
import me.tinyoverflow.bookbinder.api.Toasts;
import me.tinyoverflow.bookbinder.internal.ToastOverlay;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Items;

/** A toast with an item reported while the game is still starting. Has to be the first test. */
public class StartToastGameTest implements ClientModInitializer, FabricClientGameTest {
    private static final String MOD = "bookbinder-gametest";

    @Override
    public void onInitializeClient() {
        Toasts.show(BookToast.of(MOD, Component.literal("From the start")).icon(Items.BELL).id("start").stay());
    }

    @Override
    public void runTest(ClientGameTestContext context) {
        context.waitFor(client -> !ToastOverlay.get().visible().isEmpty());
        context.runOnClient(client -> check(ToastOverlay.get().visible().getFirst().height() >= 22, "The font was not ready"));
        Toasts.close(MOD, "start");
        context.waitFor(client -> ToastOverlay.get().visible().isEmpty());
    }
}
