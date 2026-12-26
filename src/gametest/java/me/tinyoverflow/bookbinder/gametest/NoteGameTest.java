package me.tinyoverflow.bookbinder.gametest;

import static me.tinyoverflow.bookbinder.gametest.SkinGameTest.check;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.Locale;
import java.util.function.Consumer;
import me.tinyoverflow.bookbinder.api.Design;
import me.tinyoverflow.bookbinder.internal.Config;
import me.tinyoverflow.bookbinder.example.NoteBook;
import me.tinyoverflow.bookbinder.internal.BookClock;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.util.Util;

/** Uses the notes next to a book, in large and in small windows. */
public class NoteGameTest implements FabricClientGameTest {
    private ClientGameTestContext context;
    private long frozen;

    @Override
    public void runTest(ClientGameTestContext context) {
        this.context = context;
        try (var game = context.worldBuilder().create()) {
            window(1920, 1080, 3);
            worksLikeAPage();
            movesBehindTheBook();
            cornerInSmallWindows();
            screenshots();
        } finally {
            BookClock.millis = Util::getMillis;
        }
    }

    private void worksLikeAPage() {
        open();
        tab(1);
        context.waitTicks(10);
        click(440, 108);
        context.getInput().typeChars("ab");
        context.waitTick();
        click(440, 130);
        book(book -> check(book.written.equals("ab") && book.clicks == 1, "Written: " + book.written + ", clicks: " + book.clicks));
        point(440, 150);
        context.getInput().scroll(-10);
        context.waitTicks(15);
        context.takeScreenshot("note-scrolled");
        click(440, 60);
        book(book -> check(book.clicks == 1, "Clicked something that was scrolled away"));
    }

    private void movesBehindTheBook() {
        open();
        double[] before = context.computeOnClient(client -> new double[] {((NoteBook) client.gui.screen()).screenX(0)});
        tab(2);
        context.waitTicks(20);
        context.takeScreenshot("note-hidden");
        book(book -> check(book.screenX(0) == before[0], "The book moved"));
        tab(0);
        context.waitTicks(20);
        click(300, 60);
        context.waitTicks(20);
        book(book -> check(!book.model.explained, "The switch did not turn off"));
    }

    private void cornerInSmallWindows() {
        window(854, 480, 2);
        open();
        tab(1);
        context.waitTicks(20);
        context.takeScreenshot("note-corner");
        click(403, 30);
        context.waitTicks(5);
        context.takeScreenshot("note-open");
        click(100, 85);
        context.getInput().typeChars("c");
        context.waitTick();
        click(45, 108);
        book(book -> check(book.written.equals("c") && book.clicks == 1, "On the open note: " + book.written + ", " + book.clicks));
        context.getInput().pressKey(InputConstants.KEY_ESCAPE);
        context.waitTick();
        click(45, 108);
        book(book -> check(book.clicks == 1, "Escape did not close the note"));

        tab(0);
        context.waitTicks(20);
        click(403, 30);
        context.waitTicks(3);
        // The entries lie below the note, so the click only puts it away.
        click(60, 185);
        click(60, 60);
        book(book -> check(book.model.selected == book.model.mobs.get(1), "Selected: " + book.model.selected));
        tab(2);
        context.waitTicks(20);
        click(403, 30);
        context.takeScreenshot("note-no-corner");
        window(1920, 1080, 3);
    }

    private void screenshots() {
        for (Design design : Design.values()) {
            String name = design.name().toLowerCase(Locale.ROOT);
            context.runOnClient(client -> Config.get().setDesign(design));
            open();
            context.waitTicks(3);
            context.takeScreenshot("note-" + name);
            halfway("note-turning-" + name, 70);
        }
        context.runOnClient(client -> Config.get().setDesign(Design.LIGHT));
        window(854, 480, 2);
        open();
        click(403, 30);
        context.waitTicks(3);
        halfway("note-rolling", 70);
        window(1920, 1080, 3);
    }

    /** Selects the next entry and stops the time while its note is on the way. */
    private void halfway(String name, int millis) {
        context.runOnClient(client -> {
            frozen = Util.getMillis();
            BookClock.millis = () -> frozen;
        });
        context.waitTicks(2);
        book(book -> book.model.selected = book.model.mobs.get(1));
        context.waitTicks(2);
        context.runOnClient(client -> frozen += millis);
        context.waitTicks(2);
        context.takeScreenshot(name);
        context.runOnClient(client -> BookClock.millis = Util::getMillis);
    }

    private void open() {
        context.setScreen(NoteBook::new);
        context.waitTicks(2);
    }

    private void book(Consumer<NoteBook> action) {
        context.runOnClient(client -> action.accept((NoteBook) client.gui.screen()));
    }

    private void tab(int index) {
        click(-12, 16 + index * 30 + 13);
    }

    private void point(double x, double y) {
        double[] position = context.computeOnClient(client -> {
            var book = (NoteBook) client.gui.screen();
            int scale = client.getWindow().getGuiScale();
            return new double[] {book.screenX(x) * scale, book.screenY(y) * scale};
        });
        context.getInput().setCursorPos(position[0], position[1]);
        context.waitTick();
    }

    private void click(double x, double y) {
        point(x, y);
        context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
        context.waitTick();
    }

    private void window(int width, int height, int guiScale) {
        context.getInput().resizeWindow(width, height);
        context.runOnClient(client -> {
            client.options.guiScale().set(guiScale);
            client.resizeGui();
        });
        context.waitTick();
    }
}
