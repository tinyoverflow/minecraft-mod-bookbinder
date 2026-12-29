package me.tinyoverflow.bookbinder.gametest;

import static me.tinyoverflow.bookbinder.gametest.SkinGameTest.check;

import com.mojang.blaze3d.platform.InputConstants;
import com.terraformersmc.modmenu.ModMenu;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import me.tinyoverflow.bookbinder.api.BookbinderScreen;
import me.tinyoverflow.bookbinder.api.Design;
import me.tinyoverflow.bookbinder.api.Skins;
import me.tinyoverflow.bookbinder.api.settings.BookbinderSettings;
import me.tinyoverflow.bookbinder.example.ExampleSettings;
import me.tinyoverflow.bookbinder.example.NoteBook;
import me.tinyoverflow.bookbinder.internal.AllMods;
import me.tinyoverflow.bookbinder.internal.BookHeight;
import me.tinyoverflow.bookbinder.internal.Config;
import me.tinyoverflow.bookbinder.internal.TabOrder;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;

/** The book with the settings of all mods, in the main menu and in a world. */
public class SettingsGameTest implements FabricClientGameTest {
    private static final String EXAMPLE = "bookbinder-example";
    private static final int ROW = 24;

    private ClientGameTestContext context;
    private Driver driver;

    @Override
    public void runTest(ClientGameTestContext context) {
        this.context = context;
        driver = new Driver(context);
        driver.window(1920, 1080, 3);
        contents();
        foreignSettings();
        if (FabricLoader.getInstance().isModLoaded("modmenu")) context.runOnClient(client -> {
            var screen = ModMenu.getConfigScreen(EXAMPLE, new TitleScreen());
            check(screen instanceof BookbinderScreen, "Mod Menu does not know the chapter: " + screen);
            check(ModMenu.getConfigScreen("bookbinder", new TitleScreen()) instanceof BookbinderScreen, "Mod Menu does not know the library");
            check(!Config.get().allMods().isActive(), "Two lists of mods");
        });
        changesValues();
        searches();
        needsAWorld();
        ownChapter();
        for (var failure : BrokenSettings.Failure.values()) survives(failure);
        // It names the same book twice, but the chapter for all mods still works.
        open("bookbinder");
        context.runOnClient(client -> check(client.gui.screen() instanceof BookbinderScreen, "Books with the same name"));
        try (var game = context.worldBuilder().create()) {
            context.setScreen(() -> new PauseScreen(true));
            context.waitTicks(5);
            context.takeScreenshot("settings-pause");
            comesBackToTheBook();
            screenshots();
            ExampleSettings.MODE.set(ExampleSettings.Mode.ALL);
            open(EXAMPLE);
            driver.point(290, 32 + 2 * ROW + 10);
            context.waitTicks(20);
            context.takeScreenshot("settings-preview");
            ExampleSettings.MODE.set(ExampleSettings.Mode.BEST);
        }
        context.setScreen(TitleScreen::new);
    }

    private void open(String mod) {
        context.setScreen(() -> mod == null ? BookbinderSettings.createScreen(null) : BookbinderSettings.createScreen(null, mod));
        context.waitTicks(2);
    }

    /** Row on the right page, slider rows count a little more. */
    private void row(int index) {
        driver.click(290, 32 + index * ROW + 10);
    }

    private void category(int index) {
        driver.click(60, 51 + index * 19 + 8);
    }

    private void key(int key) {
        context.getInput().pressKey(key);
        context.waitTick();
    }

    private void type(String text) {
        context.getInput().typeChars(text);
        context.waitTicks(2);
    }

    private void clear() {
        key(InputConstants.KEY_ESCAPE);
    }

    private void contents() {
        // With Mod Menu it would be a shorter list.
        context.runOnClient(client -> Config.get().setAllMods(AllMods.ALWAYS));
        context.setScreen(TitleScreen::new);
        context.waitTicks(30);
        context.takeScreenshot("settings-menu");
        open(null);
        context.takeScreenshot("settings-contents-own");
        type("bookbinder ex");
        context.waitTicks(15);
        context.takeScreenshot("settings-contents");
        driver.click(294, 195);
        context.waitTicks(15);
        context.takeScreenshot("settings-chapter");
        // The arrow leads back.
        driver.click(22, 16);
        context.waitTicks(15);
        driver.click(294, 195);
        key(InputConstants.KEY_ESCAPE);
        context.runOnClient(client -> check(!(client.gui.screen() instanceof BookbinderScreen), "Escape did not leave the book"));
        context.runOnClient(client -> Config.get().setAllMods(AllMods.AUTOMATIC));
    }

    /** With and without Mod Menu, whose interface is embedded. */
    private void foreignSettings() {
        context.runOnClient(client -> Config.get().setAllMods(AllMods.ALWAYS));
        open(null);
        Screen book = context.computeOnClient(client -> client.gui.screen());
        type("minecraft");
        context.waitTicks(15);
        context.takeScreenshot("settings-foreign");
        driver.click(294, 195);
        context.runOnClient(client -> {
            // Mod Menu has its own screen for the game, and which one wins depends on the order of the mods.
            check(client.gui.screen() instanceof ForeignMenu.ForeignScreen || FabricLoader.getInstance().isModLoaded("modmenu") && client.gui.screen() instanceof OptionsScreen, "Not the settings of the other mod: " + client.gui.screen());
            client.gui.screen().onClose();
            check(client.gui.screen() == book, "Not back in the book");
        });
        clear();
        // The switch for libraries.
        driver.click(100, 194);
        context.waitTicks(15);
        context.takeScreenshot("settings-libraries");
        type("fabric loader");
        driver.click(294, 195);
        context.waitTicks(15);
        context.takeScreenshot("settings-foreign-broken");
        context.runOnClient(client -> {
            check(client.gui.screen() == book, "The broken settings closed the book");
            ForeignMenu.failsLater = true;
        });
        open(null);
        Screen again = context.computeOnClient(client -> client.gui.screen());
        type("fabric loader");
        driver.click(294, 195);
        context.waitTicks(5);
        context.runOnClient(client -> {
            check(client.gui.screen() == again, "The failing screen closed the book");
            ForeignMenu.failsLater = false;
            Config.get().setAllMods(AllMods.NEVER);
        });
        open(null);
        context.waitTicks(15);
        context.takeScreenshot("settings-contents-few");
        context.runOnClient(client -> Config.get().setAllMods(AllMods.AUTOMATIC));
    }

    private void changesValues() {
        ExampleSettings.THROUGH_WALLS.set(true);
        ExampleSettings.MODE.set(ExampleSettings.Mode.BEST);
        open(EXAMPLE);
        row(0);
        check(!ExampleSettings.THROUGH_WALLS.get(), "The switch did not turn off");
        row(1);
        context.waitTicks(15);
        driver.point(330, 32 + ROW + 30);
        context.waitTicks(15);
        context.takeScreenshot("settings-peek");
        driver.click(330, 32 + ROW + 30);
        check(ExampleSettings.MODE.get() == ExampleSettings.Mode.ALL, "The choice is " + ExampleSettings.MODE.get());
        // Now there is a slider below it, dragged to its end.
        context.waitTicks(2);
        ExampleSettings.DISTANCE.set(16);
        slide();
        check(ExampleSettings.DISTANCE.get() > 16, "No slider");
        ExampleSettings.MODE.set(ExampleSettings.Mode.BEST);
        context.waitTicks(2);
        ExampleSettings.DISTANCE.set(16);
        slide();
        check(ExampleSettings.DISTANCE.get() == 16, "The hidden slider still works");
        key(InputConstants.KEY_ESCAPE);
        ExampleSettings.DISTANCE.set(64);
        ExampleSettings.THROUGH_WALLS.set(true);
    }

    private void slide() {
        for (int y = 32 + 2 * ROW + 8; y < 32 + 3 * ROW + 8; y += 4) driver.click(370, y);
    }

    private void searches() {
        open(EXAMPLE);
        type("chest");
        context.waitTicks(15);
        context.takeScreenshot("settings-search");
        for (int i = 0; i < 5; i++) key(InputConstants.KEY_BACKSPACE);
        type("delete");
        context.waitTicks(15);
        context.takeScreenshot("settings-search-other");
        type("x");
        context.waitTicks(15);
        context.takeScreenshot("settings-search-nothing");
        // Still nothing, and nothing was chosen before. Without its search the chapter would be left by the first Escape.
        type("y");
        key(InputConstants.KEY_BACKSPACE);
        key(InputConstants.KEY_ESCAPE);
        context.runOnClient(client -> check(client.gui.screen() instanceof BookbinderScreen, "The first Escape left the book"));
        key(InputConstants.KEY_ESCAPE);
        context.runOnClient(client -> check(!(client.gui.screen() instanceof BookbinderScreen), "The second Escape did not leave the book"));
    }

    private void needsAWorld() {
        open(EXAMPLE);
        category(2);
        context.waitTicks(15);
        context.takeScreenshot("settings-unavailable");
    }

    private void ownChapter() {
        var height = context.computeOnClient(client -> Config.get().bookHeight());
        context.runOnClient(client -> Config.get().setBookHeight(BookHeight.AUTOMATIC));
        open("bookbinder");
        context.waitTicks(15);
        context.takeScreenshot("settings-own");
        // Two in a group with a title, but the first one has none.
        for (int i = 1; i < 6; i++) {
            driver.click(60, 51 + i * 19 + 8 + (i + 1) / 2 * 21);
            context.waitTicks(15);
            context.takeScreenshot("settings-own-" + i);
        }
        // The last category is the book with notes.
        row(0);
        driver.click(382 - 34 + 6, 32 + ROW + 10);
        TabOrder order = Config.get().tabOrder("bookbinder-example:notes");
        check(order.hidden().contains("bookbinder-example:mobs"), "Hidden: " + order);
        check(order.order().get(2).equals("bookbinder-example:note"), "Order: " + order);
        context.takeScreenshot("settings-own-arranged");
        driver.click(294, context.computeOnClient(client -> BookbinderScreen.getBookHeight()) - 25);
        check(Config.get().tabOrder("bookbinder-example:notes").equals(TabOrder.NONE), "Not reset");
        context.runOnClient(client -> Config.get().setBookHeight(height));
    }

    private void survives(BrokenSettings.Failure failure) {
        BrokenSettings.failure = failure;
        open("bookbinder-gametest");
        row(0);
        category(1);
        context.waitTicks(2);
        if (failure == BrokenSettings.Failure.EXPLAIN) context.takeScreenshot("settings-broken");
        context.runOnClient(client -> check(client.gui.screen() instanceof BookbinderScreen, failure + " closed the book"));
        driver.click(22, 16);
        context.runOnClient(client -> check(client.gui.screen() == null || !(client.gui.screen() instanceof BookbinderScreen), failure + ": no way back"));
        // The same through the table of contents.
        open(null);
        type("Bookbinder GameTest");
        driver.click(294, 195);
        context.waitTicks(2);
        driver.click(22, 16);
        context.waitTicks(2);
        context.runOnClient(client -> check(client.gui.screen() instanceof BookbinderScreen, failure + ": not in the table of contents"));
    }

    private void comesBackToTheBook() {
        context.setScreen(NoteBook::new);
        context.waitTicks(2);
        Screen before = context.computeOnClient(client -> client.gui.screen());
        driver.click(-12, 16 + 30 + 13);
        driver.click(context.computeOnClient(client -> ((NoteBook) client.gui.screen()).getSettingsTabArea()));
        context.waitTicks(15);
        context.takeScreenshot("settings-from-book");
        category(2);
        context.waitTicks(15);
        context.takeScreenshot("settings-page");
        // To the table of contents and from there into another chapter. Escape still leads back to the book.
        driver.click(100, 195);
        context.waitTicks(5);
        driver.click(294, 195);
        context.waitTicks(5);
        key(InputConstants.KEY_ESCAPE);
        context.runOnClient(client -> {
            check(client.gui.screen() == before, "Another screen: " + client.gui.screen());
            check(((NoteBook) before).getTab().id().getPath().equals("note"), "Another page");
        });
        context.runOnClient(client -> Config.get().setTabOrder("bookbinder-example:notes", new TabOrder(List.of(), Set.of("bookbinder-example:note", "bookbinder-example:plain", "bookbinder-example:figures", "bookbinder-example:exhibits"))));
        driver.click(context.computeOnClient(client -> ((NoteBook) client.gui.screen()).getSettingsTabArea()));
        key(InputConstants.KEY_ESCAPE);
        context.waitTicks(2);
        context.takeScreenshot("settings-one-tab-left");
        context.runOnClient(client -> {
            check(((NoteBook) before).getTab().id().getPath().equals("mobs"), "A hidden page is open");
            Config.get().setTabOrder("bookbinder-example:notes", TabOrder.NONE);
        });
    }

    private void screenshots() {
        Design before = context.computeOnClient(client -> Skins.getDesign());
        for (Design design : Design.values()) {
            context.runOnClient(client -> Config.get().setDesign(design));
            open(EXAMPLE);
            driver.point(290, 32 + ROW + 10);
            context.waitTicks(15);
            context.takeScreenshot("settings-" + design.name().toLowerCase(Locale.ROOT));
        }
        context.runOnClient(client -> Config.get().setDesign(Design.LIGHT));
        driver.window(854, 480, 2);
        open(EXAMPLE);
        driver.point(290, 32 + ROW + 10);
        driver.click(401, 30);
        context.waitTicks(20);
        context.takeScreenshot("settings-small");
        driver.window(1920, 1080, 3);
        context.runOnClient(client -> Config.get().setDesign(before));
    }
}
