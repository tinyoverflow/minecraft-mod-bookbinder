package me.tinyoverflow.bookbinder.gametest;

import static me.tinyoverflow.bookbinder.gametest.SkinGameTest.check;

import java.util.List;
import java.util.Locale;
import java.util.function.LongSupplier;
import me.tinyoverflow.bookbinder.api.BookToast;
import me.tinyoverflow.bookbinder.api.Design;
import me.tinyoverflow.bookbinder.api.Skins;
import me.tinyoverflow.bookbinder.api.Toasts;
import me.tinyoverflow.bookbinder.example.ExampleBook;
import me.tinyoverflow.bookbinder.internal.Config;
import me.tinyoverflow.bookbinder.internal.ToastOverlay;
import me.tinyoverflow.bookbinder.internal.ToastPosition;
import me.tinyoverflow.bookbinder.internal.ToastStack;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.MusicToastDisplayState;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;

/** Shows toasts in the game. The time only runs in {@link #advance}. */
public class ToastGameTest implements FabricClientGameTest {
    private static final String MOD = "bookbinder-gametest";
    private final ToastOverlay overlay = ToastOverlay.get();
    private ClientGameTestContext context;
    private volatile long now;

    @Override
    public void runTest(ClientGameTestContext context) {
        this.context = context;
        LongSupplier real = overlay.clock;
        context.runOnClient(client -> overlay.clock = () -> now);
        try (var game = context.worldBuilder().create()) {
            context.getInput().resizeWindow(1680, 944);
            context.runOnClient(client -> {
                client.options.guiScale().set(4);
                client.resizeGui();
                client.gui.toastManager().clear();
            });
            showsInTheWorld();
            showsAboveScreens();
            updatesById();
            staysBelowMinecraft();
            staysBelowTheMusic();
            staysBelowBossBars(game);
            everyPosition();
            anyThread();
            hiddenHudPauses();
            disabledMod();
            rejectsMistakes();
            survivesBrokenToasts();
            longText();
            Toasts.show(toast("Staying").id("x").stay());
            advance(1000);
            check(count() == 1, "No toast before leaving");
        }
        advance(1000);
        check(count() == 0, "Still there after leaving the world");
        context.runOnClient(client -> overlay.clock = real);
    }

    private void showsInTheWorld() {
        Toasts.show(toast("Chest remembered").text(Component.literal("It is in the book now.")).icon(Items.WRITABLE_BOOK));
        advance(100);
        context.takeScreenshot("toast-sliding");
        advance(900);
        check(count() == 1 && first().shown() == 1, "Not arrived");
        context.takeScreenshot("toast-world");
        advance(6000);
        check(count() == 0, "Does not go away");
    }

    private void showsAboveScreens() {
        context.setScreen(ExampleBook::new);
        Toasts.show(toast("Above the book").text(Component.literal("With a sprite")).icon(Identifier.withDefaultNamespace("icon/checkmark")));
        advance(1000);
        context.takeScreenshot("toast-screen");
        context.setScreen(() -> null);
        clear();
    }

    private void updatesById() {
        Toasts.show(toast("Loading").text(Component.literal("385 of 1284")).icon(Items.KNOWLEDGE_BOOK).id("load").progress(.3).stay());
        advance(10_000);
        check(count() == 1 && first().shown() == 1, "Does not stay");
        context.takeScreenshot("toast-loading");
        Toasts.show(toast("Loaded").text(Component.literal("All 1284")).icon(Items.KNOWLEDGE_BOOK).id("load").progress(1));
        advance(1000);
        check(count() == 1 && first().content().toast().getTitle().getString().equals("Loaded"), "Not updated");
        context.takeScreenshot("toast-loaded");
        advance(6000);
        check(count() == 0, "Does not go away after loading");
    }

    private void staysBelowMinecraft() {
        context.runOnClient(client -> SystemToast.add(client.gui.toastManager(), SystemToast.SystemToastId.PERIODIC_NOTIFICATION, Component.literal("Minecraft"), Component.literal("First")));
        Toasts.show(toast("Bookbinder").id("x").stay());
        advance(1000);
        check(first().offset() == 35, "Offset next to Minecraft: " + first().offset());
        context.takeScreenshot("toast-vanilla");
        position(ToastPosition.TOP_LEFT);
        advance(1000);
        check(first().offset() == 5, "Moved without a reason: " + first().offset());
        position(ToastPosition.TOP_RIGHT);
        context.runOnClient(client -> client.gui.toastManager().clear());
        advance(1000);
        check(first().offset() == 5, "Does not move up again: " + first().offset());
        clear();
    }

    private void staysBelowTheMusic() {
        position(ToastPosition.TOP_LEFT);
        Toasts.show(toast("Bookbinder").id("x").stay());
        context.runOnClient(client -> {
            client.gui.toastManager().setMusicToastDisplayState(MusicToastDisplayState.PAUSE_AND_TOAST);
            client.options.musicToast().set(MusicToastDisplayState.PAUSE_AND_TOAST);
            client.gui.toastManager().showNowPlayingToast();
        });
        advance(1000);
        check(first().offset() == 33, "Offset below the music: " + first().offset());
        context.takeScreenshot("toast-music");
        context.runOnClient(client -> {
            client.options.musicToast().set(MusicToastDisplayState.NEVER);
            client.gui.toastManager().setMusicToastDisplayState(MusicToastDisplayState.NEVER);
        });
        advance(1000);
        check(first().offset() == 5, "Offset without music: " + first().offset());
        clear();
    }

    private void staysBelowBossBars(TestSingleplayerContext game) {
        position(ToastPosition.TOP);
        Toasts.show(toast("Bookbinder").id("x").stay());
        for (int i = 1; i <= 2; i++) {
            game.getServer().runCommand("bossbar add test:bar" + i + " \"Boss\"");
            game.getServer().runCommand("bossbar set test:bar" + i + " players @a");
            advance(1000);
            check(first().offset() == 8 + 19 * i, "Offset with " + i + " boss bars: " + first().offset());
        }
        context.takeScreenshot("toast-boss");
        for (int i = 1; i <= 2; i++) game.getServer().runCommand("bossbar remove test:bar" + i);
        clear();
    }

    private void everyPosition() {
        for (ToastPosition position : ToastPosition.values()) {
            position(position);
            Toasts.show(toast("Gold").text(Component.literal("First of three")).icon(Items.GOLD_INGOT));
            Toasts.show(toast("Iron").text(Component.literal("This one needs a little more room than the others")).icon(Items.IRON_INGOT));
            Toasts.show(toast("Bread").icon(Items.BREAD));
            String name = position.name().toLowerCase(Locale.ROOT);
            advance(200);
            context.takeScreenshot("toast-" + name + "-sliding");
            advance(1300);
            context.takeScreenshot("toast-" + name);
            context.runOnClient(client -> {
                int width = client.getWindow().getGuiScaledWidth();
                int height = client.getWindow().getGuiScaledHeight();
                var places = overlay.visible().stream().map(it -> overlay.place(it, width, height)).toList();
                check(places.size() == 3, position + ": " + places);
                for (int i = 0; i < 3; i++) {
                    var place = places.get(i);
                    check(place.x() >= 5 && place.x() + place.width() <= width - 5 && place.y() >= 5 && place.y() + place.height() <= height - 5, position + " outside: " + place);
                    if (i == 0) continue;
                    var before = places.get(i - 1);
                    double gap = position.isTop() ? place.y() - before.y() - before.height() : before.y() - place.y() - place.height();
                    check(Math.abs(gap - 3) < .01, position + " gap: " + gap);
                }
            });
            clear();
        }
        position(ToastPosition.TOP_RIGHT);
    }

    private void anyThread() {
        var thread = new Thread(() -> Toasts.show(toast("From another thread")));
        thread.start();
        try {
            thread.join();
        } catch (InterruptedException e) {
            throw new AssertionError(e);
        }
        advance(500);
        check(count() == 1, "Nothing from the other thread");
        clear();
    }

    private void hiddenHudPauses() {
        Toasts.show(toast("Hidden"));
        advance(1000);
        context.runOnClient(client -> client.gui.hud.toggle());
        advance(20_000);
        context.takeScreenshot("toast-hidden");
        context.runOnClient(client -> client.gui.hud.toggle());
        advance(1000);
        check(count() == 1 && first().shown() == 1, "Missed while the HUD was hidden");
        clear();
    }

    private void disabledMod() {
        Toasts.show(toast("Staying").id("x").stay());
        advance(1000);
        context.runOnClient(client -> Config.get().setToastsEnabled(MOD, false));
        Toasts.show(toast("Another one"));
        Toasts.show(BookToast.of("other-mod", Component.literal("Other mod")));
        advance(1000);
        check(count() == 1 && first().content().toast().getModId().equals("other-mod"), "Turned off: " + overlay.visible().size());
        context.runOnClient(client -> Config.get().setToastsEnabled(MOD, true));
        clear();
    }

    private void rejectsMistakes() {
        for (var wrong : List.of(BookToast.of(" ", Component.literal("No mod")), toast("Nobody can close it").stay())) {
            try {
                Toasts.show(wrong);
            } catch (IllegalArgumentException e) {
                continue;
            }
            throw new AssertionError("Accepted: " + wrong.getTitle().getString());
        }
    }

    private void survivesBrokenToasts() {
        ItemLike broken = () -> {
            throw new IllegalStateException("Broken on purpose");
        };
        Toasts.show(toast("Broken").icon(broken));
        Toasts.show(toast("Fine"));
        advance(1000);
        check(count() == 1 && first().content().toast().getTitle().getString().equals("Fine"), "The broken toast is in the way");
        for (Runnable wrong : List.<Runnable>of(() -> BookToast.of(MOD, null), () -> toast("No text").text(null))) {
            try {
                wrong.run();
            } catch (NullPointerException e) {
                continue;
            }
            throw new AssertionError("Accepted null");
        }
        clear();
    }

    private void longText() {
        String title = "Einige Behälter konnten nicht gespeichert werden";
        String text = "Drei Truhen am Hafen sind inzwischen verschwunden. Öffne die übrigen Behälter noch einmal, damit das Buch ihren Inhalt kennt. Betroffen: Fischereihafenlagerhallenverwaltung";
        for (Design design : Design.values()) {
            context.runOnClient(client -> Skins.setDesign(design));
            Toasts.show(toast(title).text(Component.literal(text)).icon(Items.WRITABLE_BOOK));
            Toasts.show(toast("Loading").text(Component.literal("385 of 1284")).icon(Items.KNOWLEDGE_BOOK).progress(.3));
            advance(1000);
            var layout = first().content().layout();
            check(String.join("", layout.text()).replace(" ", "").equals(text.replace(" ", "")), "Text is missing: " + layout.text());
            context.takeScreenshot("toast-long-" + design.name().toLowerCase(Locale.ROOT));
            clear();
        }
        context.runOnClient(client -> Skins.setDesign(Design.LIGHT));
    }

    private static BookToast toast(String title) {
        return BookToast.of(MOD, Component.literal(title));
    }

    private void position(ToastPosition position) {
        context.runOnClient(client -> Config.get().setToastPosition(position));
    }

    private int count() {
        return context.computeOnClient(client -> overlay.visible().size());
    }

    private ToastStack.Entry<ToastOverlay.Content> first() {
        return context.computeOnClient(client -> overlay.visible().getFirst());
    }

    private void clear() {
        Toasts.close(MOD, "x");
        advance(7000);
        check(count() == 0, "Not empty");
    }

    private void advance(int millis) {
        for (int i = 0; i < millis; i += 50) {
            now += 50;
            context.waitTick();
        }
    }
}
