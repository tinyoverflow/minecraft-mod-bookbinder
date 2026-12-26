package me.tinyoverflow.bookbinder.gametest;

import static me.tinyoverflow.bookbinder.gametest.SkinGameTest.check;

import com.mojang.blaze3d.platform.InputConstants;
import me.tinyoverflow.bookbinder.api.TabSide;
import me.tinyoverflow.bookbinder.internal.BookLayout;
import me.tinyoverflow.bookbinder.api.Area;
import me.tinyoverflow.bookbinder.api.BookPage;
import me.tinyoverflow.bookbinder.api.BookTab;
import me.tinyoverflow.bookbinder.api.BookbinderScreen;
import me.tinyoverflow.bookbinder.api.Design;
import me.tinyoverflow.bookbinder.internal.Config;
import me.tinyoverflow.bookbinder.example.ExampleBook;
import me.tinyoverflow.bookbinder.internal.ToastOverlay;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Uses a book with mouse and keyboard. */
public class BookGameTest implements FabricClientGameTest {
    private static final int LEFT = InputConstants.MOUSE_BUTTON_LEFT;
    private ClientGameTestContext context;

    @Override
    public void runTest(ClientGameTestContext context) {
        this.context = context;
        try (var game = context.worldBuilder().create()) {
            window(1680, 944, 4);
            homeFieldKeepsTheFocus();
            otherFieldsWantAClick();
            draggingSelectsText();
            scrollsBothPages();
            buttonsAndClosing();
            survivesResizing();
            limitsTheTabs();
            opensOnAnyTab();
            showsToasts();
            screenshots();
        }
    }

    private void homeFieldKeepsTheFocus() {
        open();
        type("Row 1");
        book(book -> check(book.getQuery().equals("Row 1"), "Typed: " + book.getQuery()));
        click(60, 48 + 11 + 5);
        type("0");
        book(book -> {
            check(book.getSelected() == 10, "Selected: " + book.getSelected());
            check(book.getQuery().equals("Row 10"), "Lost the focus: " + book.getQuery());
        });
        tab(1);
        tab(0);
        type("x");
        book(book -> check(book.getQuery().equals("Row 10x"), "No focus after coming back: " + book.getQuery()));
    }

    private void otherFieldsWantAClick() {
        open();
        tab(1);
        type("a");
        click(300, 53);
        type("b");
        click(300, 150);
        type("c");
        book(book -> {
            check(book.getNote().equals("b"), "Note: " + book.getNote());
            check(book.getQuery().isEmpty(), "The hidden field was changed: " + book.getQuery());
            check(book.getFocused() == null, "Focus: " + book.getFocused());
        });
    }

    private void draggingSelectsText() {
        open();
        type("abcdef");
        point(170, 35);
        context.getInput().holdMouse(LEFT);
        context.waitTick();
        point(20, 100);
        context.getInput().releaseMouse(LEFT);
        type("z");
        book(book -> check(book.getQuery().equals("z"), "The text was not selected: " + book.getQuery()));
    }

    private void scrollsBothPages() {
        open();
        point(100, 100);
        context.getInput().scroll(-2);
        context.waitTicks(10);
        book(book -> check(book.getListScroll().getOffset() == 44 && book.getBlockScroll().getOffset() == 0, "Left page: " + offsets(book)));
        point(300, 100);
        context.getInput().scroll(-1);
        context.waitTicks(10);
        book(book -> check(book.getListScroll().getOffset() == 44 && book.getBlockScroll().getOffset() == 22, "Right page: " + offsets(book)));

        point(186, 80);
        context.getInput().holdMouse(LEFT);
        context.waitTick();
        point(186, 215);
        context.getInput().releaseMouse(LEFT);
        context.waitTick();
        book(book -> check(book.getListScroll().getOffset() == book.getListScroll().getMax(), "Dragged: " + offsets(book)));
        point(186, 60);
        book(book -> check(book.getListScroll().getOffset() == book.getListScroll().getMax(), "Still dragging: " + offsets(book)));
    }

    private static String offsets(PlainBook book) {
        return book.getListScroll().getOffset() + "/" + book.getBlockScroll().getOffset();
    }

    private void buttonsAndClosing() {
        open();
        click(250, 193);
        book(book -> check(book.getClicks() == 1, "Clicks: " + book.getClicks()));
        point(250, 193);
        context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_RIGHT);
        context.waitTick();
        book(book -> check(book.getClicks() == 1, "The right mouse button clicks, too"));
        context.getInput().pressKey(InputConstants.KEY_ESCAPE);
        context.waitTicks(2);
        context.runOnClient(client -> check(client.gui.screen() == null, "Escape does not close the book"));
    }

    private void survivesResizing() {
        open();
        type("Row");
        window(640, 480, 2);
        type(" 2");
        click(60, 48 + 11 + 5);
        book(book -> {
            check(book.getQuery().equals("Row 2"), "Search after resizing: " + book.getQuery());
            check(book.getSelected() == 20, "A click hits row " + book.getSelected());
            wholePixels(book);
        });
        tab(1);
        click(300, 47);
        type("a");
        window(1680, 944, 4);
        type("b");
        book(book -> {
            check(book.getTab().id().getPath().equals("notes"), "Tab after resizing: " + book.getTab().id());
            check(book.getNote().equals("ab"), "Note after resizing: " + book.getNote());
            wholePixels(book);
        });
        tab(0);
        book(book -> check(book.getFocused() instanceof EditBox box && box.getValue().equals("Row 2"), "Focus: " + book.getFocused()));
    }

    private static void wholePixels(PlainBook book) {
        int scale = net.minecraft.client.Minecraft.getInstance().getWindow().getGuiScale();
        for (double value : new double[] {book.screenX(0) * scale, book.screenY(0) * scale}) {
            check(Math.abs(value - Math.rint(value)) < 0.001, "The book starts at " + value);
        }
    }

    private void limitsTheTabs() {
        var tab = new BookTab(Identifier.fromNamespaceAndPath("bookbinder-example", "tab"), Component.empty(), () -> new ItemStack(Items.BOOK), BookPage.EMPTY, BookPage.EMPTY);
        for (int count : new int[] {0, 2}) context.runOnClient(client -> {
            var book = new BookbinderScreen(Component.empty()) {
                @Override
                protected List<BookTab> tabs() {
                    return Collections.nCopies(count, tab);
                }
            };
            try {
                book.init(480, 270);
            } catch (IllegalArgumentException e) {
                return;
            }
            throw new AssertionError(count + " equal tabs are allowed");
        });
    }

    private void opensOnAnyTab() {
        var opened = new ArrayList<String>();
        class Book extends BookbinderScreen {
            Book() {
                super(Component.empty());
            }

            @Override
            protected List<BookTab> tabs() {
                return List.of(tab("first"), tab("second"));
            }

            @Override
            protected void tabOpened(BookTab tab) {
                opened.add(tab.id().getPath());
            }
        }
        context.setScreen(Book::new);
        context.waitTick();
        check(opened.equals(List.of("first")), "Opened: " + opened);

        opened.clear();
        context.setScreen(() -> {
            var book = new Book();
            // Not the same object as in the book, the id counts.
            book.openTab(tab("second"));
            return book;
        });
        context.waitTick();
        check(opened.equals(List.of("second")), "Opened: " + opened);
        Area first = BookLayout.tab(TabSide.LEFT, 0);
        double[] position = context.computeOnClient(client -> {
            var book = (Book) client.gui.screen();
            int scale = client.getWindow().getGuiScale();
            check(book.getTab().id().getPath().equals("second"), "Tab: " + book.getTab());
            return new double[] {book.screenX(first.getCenterX()) * scale, book.screenY(first.getCenterY()) * scale};
        });
        context.getInput().setCursorPos(position[0], position[1]);
        context.getInput().pressMouse(LEFT);
        context.waitTick();
        check(opened.equals(List.of("second", "first")), "The other tab is missing: " + opened);

        context.runOnClient(client -> {
            try {
                new Book().openTab(tab("unknown"));
            } catch (IllegalArgumentException e) {
                return;
            }
            throw new AssertionError("Opened an unknown tab");
        });
    }

    private void showsToasts() {
        context.setScreen(ExampleBook::new);
        context.waitTick();
        tab(3);
        clickToast(0);
        context.waitFor(client -> toastTexts().equals(List.of("It is in the book now.")));
        for (int i = 0; i < 3; i++) clickToast(3);
        context.waitFor(client -> toastTexts().equals(List.of("It is in the book now.", "3 times")));
        clickToast(5);
        clickToast(4);
        context.waitFor(client -> toastTexts().contains("Please wait"));
        context.takeScreenshot("example-toasts");
        context.waitFor(client -> toastTexts().equals(List.of("Done")));
        context.waitFor(client -> toastTexts().isEmpty());
    }

    private void clickToast(int button) {
        click(296, 34 + button * 24 + 8);
    }

    private static List<String> toastTexts() {
        return ToastOverlay.get().visible().stream().map(it -> it.content().toast().getText().getString()).toList();
    }

    private static BookTab tab(String id) {
        return new BookTab(Identifier.fromNamespaceAndPath("bookbinder-example", id), Component.literal(id), () -> new ItemStack(Items.BOOK), BookPage.EMPTY, BookPage.EMPTY);
    }

    private void screenshots() {
        for (Design design : Design.values()) {
            context.runOnClient(client -> Config.get().setDesign(design));
            String name = design.name().toLowerCase(Locale.ROOT);
            open();
            click(60, 48 + 11 + 5);
            point(219, 75);
            context.takeScreenshot("plain-" + name);
            tab(1);
            context.getInput().setCursorPos(1, 1);
            context.waitTick();
            context.takeScreenshot("plain-" + name + "-notes");
        }
        context.runOnClient(client -> Config.get().setDesign(Design.LIGHT));
    }

    private void open() {
        context.setScreen(PlainBook::new);
        context.waitTick();
    }

    private void book(Consumer<PlainBook> action) {
        context.runOnClient(client -> action.accept((PlainBook) client.gui.screen()));
    }

    private void type(String text) {
        context.getInput().typeChars(text);
        context.waitTick();
    }

    private void tab(int index) {
        Area area = BookLayout.tab(TabSide.LEFT, index);
        click(area.getCenterX(), area.getCenterY());
    }

    private void point(double x, double y) {
        double[] position = context.computeOnClient(client -> {
            var book = (BookbinderScreen) client.gui.screen();
            int scale = client.getWindow().getGuiScale();
            return new double[] {book.screenX(x) * scale, book.screenY(y) * scale};
        });
        context.getInput().setCursorPos(position[0], position[1]);
        context.waitTick();
    }

    private void click(double x, double y) {
        point(x, y);
        context.getInput().pressMouse(LEFT);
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
