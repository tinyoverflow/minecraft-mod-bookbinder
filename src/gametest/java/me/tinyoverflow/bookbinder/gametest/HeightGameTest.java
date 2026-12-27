package me.tinyoverflow.bookbinder.gametest;

import static me.tinyoverflow.bookbinder.gametest.SkinGameTest.check;

import java.util.Locale;
import me.tinyoverflow.bookbinder.api.BookbinderScreen;
import me.tinyoverflow.bookbinder.api.Design;
import me.tinyoverflow.bookbinder.api.settings.BookbinderSettings;
import me.tinyoverflow.bookbinder.example.ExampleBook;
import me.tinyoverflow.bookbinder.example.NoteBook;
import me.tinyoverflow.bookbinder.internal.BookHeight;
import me.tinyoverflow.bookbinder.internal.Config;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.gui.screens.TitleScreen;

/** Books grow with the window. All other tests use the smallest height, see {@link StartGameTest}, so their clicks hit the same things in every window. */
public class HeightGameTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        var driver = new Driver(context);
        context.runOnClient(client -> Config.get().setBookHeight(BookHeight.AUTOMATIC));
        try (var game = context.worldBuilder().create()) {
            driver.window(1920, 1080, 3);
            for (Design design : Design.values()) {
                context.runOnClient(client -> Config.get().setDesign(design));
                String name = design.name().toLowerCase(Locale.ROOT);
                context.setScreen(ExampleBook::new);
                context.waitTicks(10);
                height(context, 320);
                context.takeScreenshot("height-book-" + name);
                context.setScreen(NoteBook::new);
                context.waitTicks(10);
                context.takeScreenshot("height-note-" + name);
                context.setScreen(() -> BookbinderSettings.createScreen(new TitleScreen()));
                context.waitTicks(10);
                context.takeScreenshot("height-contents-" + name);
            }
            context.runOnClient(client -> Config.get().setDesign(Design.LIGHT));
            context.setScreen(() -> BookbinderSettings.createScreen(new TitleScreen(), "bookbinder"));
            context.waitTicks(10);
            context.takeScreenshot("height-chapter");
            // Without a note the book keeps its scale.
            context.setScreen(ExampleBook::new);
            driver.window(1280, 720, 3);
            height(context, 229);
            driver.window(1440, 810, 3);
            height(context, 254);
            // It changes while the book is open.
            context.runOnClient(client -> Config.get().setBookHeight(BookHeight.COMPACT));
            context.waitTicks(2);
            height(context, 220);
            context.takeScreenshot("height-compact");
        }
        driver.window(854, 480, 2);
        context.setScreen(TitleScreen::new);
    }

    private static void height(ClientGameTestContext context, int expected) {
        context.runOnClient(client -> check(BookbinderScreen.getBookHeight() == expected, "The book is " + BookbinderScreen.getBookHeight() + " high instead of " + expected));
    }
}
