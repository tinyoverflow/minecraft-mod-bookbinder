package me.tinyoverflow.bookbinder.gametest;

import static me.tinyoverflow.bookbinder.gametest.SkinGameTest.check;

import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Consumer;
import java.util.stream.IntStream;
import me.tinyoverflow.bookbinder.api.BookPage;
import me.tinyoverflow.bookbinder.api.BookTab;
import me.tinyoverflow.bookbinder.api.BookbinderScreen;
import me.tinyoverflow.bookbinder.api.Design;
import me.tinyoverflow.bookbinder.api.TabSide;
import me.tinyoverflow.bookbinder.api.widget.TextInput;
import me.tinyoverflow.bookbinder.example.NoteBook;
import me.tinyoverflow.bookbinder.internal.BookLayout;
import me.tinyoverflow.bookbinder.internal.Config;
import me.tinyoverflow.bookbinder.internal.TabOrder;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Tabs at all edges, arranged by the player, and more than fit. */
public class TabGameTest implements FabricClientGameTest {
    private static final class ManyTabs extends BookbinderScreen {
        ManyTabs() { super(Component.literal("Many tabs")); }

        @Override
        protected Identifier getBookId() { return id("many"); }

        @Override
        protected List<BookTab> tabs() {
            return IntStream.range(0, 14).mapToObj(i -> new BookTab(id("tab" + i), Component.literal("Tab " + i), () -> new ItemStack(Items.BOOK, i + 1), BookPage.EMPTY, BookPage.EMPTY)).toList();
        }
    }

    private ClientGameTestContext context;
    private Driver driver;

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath("many-tabs", path);
    }

    @Override
    public void runTest(ClientGameTestContext context) {
        this.context = context;
        driver = new Driver(context);
        try (var game = context.worldBuilder().create()) {
            driver.window(1920, 1080, 3);
            turnsToTheOthers();
            canBeArranged();
            screenshots();
        } finally {
            config(config -> {
                config.setTabSide(TabSide.LEFT);
                config.setTabOrder(id("many").toString(), TabOrder.NONE);
            });
        }
    }

    private void config(Consumer<Config> change) {
        context.runOnClient(client -> change.accept(Config.get()));
    }

    private void turnsToTheOthers() {
        for (TabSide side : TabSide.values()) {
            config(config -> config.setTabSide(side));
            context.setScreen(ManyTabs::new);
            context.waitTick();
            int tabs = BookLayout.tabs(side);
            book(book -> check(book.getTabArea(id("tab" + tabs)) == null, side + ": too many tabs"));
            driver.click(BookLayout.nextTabs(side, tabs));
            driver.click(BookLayout.tab(side, 0));
            book(book -> check(book.getTab().id().equals(id("tab" + tabs)), side + ": " + book.getTab().id()));
            context.takeScreenshot("tabs-many-" + side.name().toLowerCase(Locale.ROOT));
            driver.click(BookLayout.previousTabs(side));
            driver.click(BookLayout.tab(side, 1));
            book(book -> check(book.getTab().id().equals(id("tab1")), side + ": " + book.getTab().id()));
        }
    }

    private void canBeArranged() {
        config(config -> {
            config.setTabSide(TabSide.LEFT);
            config.setTabOrder(id("many").toString(), new TabOrder(List.of("many-tabs:tab3"), Set.of("many-tabs:tab0")));
        });
        context.setScreen(ManyTabs::new);
        context.waitTick();
        book(book -> {
            check(book.getTab().id().equals(id("tab3")), "First: " + book.getTab().id());
            check(book.getTabArea(id("tab0")) == null, "It is not hidden");
            check(book.getTabArea(id("tab1")).equals(BookLayout.tab(TabSide.LEFT, 1)), "Wrong order");
            // The open one can be hidden while the book is not on the screen.
            Config.get().setTabOrder(id("many").toString(), new TabOrder(List.of(), Set.of("many-tabs:tab3")));
        });
        driver.window(1900, 1080, 3);
        book(book -> check(book.getTab().id().equals(id("tab0")), "Still open: " + book.getTab().id()));
        // A mod may open a hidden one, for example with a key.
        book(book -> book.openTab(new BookTab(id("tab3"), Component.empty(), () -> ItemStack.EMPTY, BookPage.EMPTY, BookPage.EMPTY)));
        driver.window(1920, 1080, 3);
        book(book -> check(book.getTab().id().equals(id("tab3")), "The hidden tab was left: " + book.getTab().id()));
        config(config -> config.setTabOrder(id("many").toString(), TabOrder.NONE));
        keepsOneOfEachField();
    }

    private static final class FieldTabs extends BookbinderScreen {
        FieldTabs() { super(Component.literal("Fields")); }

        @Override
        protected Identifier getBookId() { return id("many"); }

        @Override
        protected List<BookTab> tabs() {
            return IntStream.range(0, 2).mapToObj(i -> new BookTab(id("tab" + i), Component.literal("Tab " + i), () -> new ItemStack(Items.BOOK),
                BookPage.left(new TextInput(Component.literal("Text"), () -> "", text -> {})), BookPage.EMPTY)).toList();
        }
    }

    private void keepsOneOfEachField() {
        context.setScreen(FieldTabs::new);
        context.waitTick();
        config(config -> config.setTabOrder(id("many").toString(), new TabOrder(List.of(), Set.of("many-tabs:tab0"))));
        driver.window(1900, 1080, 3);
        book(book -> {
            check(book.getTab().id().equals(id("tab1")), "Still open: " + book.getTab().id());
            check(book.children().size() == 1, "Fields: " + book.children().size());
        });
        config(config -> config.setTabOrder(id("many").toString(), TabOrder.NONE));
        driver.window(1920, 1080, 3);
    }

    private void screenshots() {
        for (TabSide side : TabSide.values()) for (Design design : Design.values()) {
            config(config -> config.setTabSide(side));
            context.runOnClient(client -> Config.get().setDesign(design));
            context.setScreen(NoteBook::new);
            context.waitTicks(20);
            context.takeScreenshot("tabs-" + side.name().toLowerCase(Locale.ROOT) + "-" + design.name().toLowerCase(Locale.ROOT));
        }
        context.runOnClient(client -> Config.get().setDesign(Design.LIGHT));
        driver.window(854, 480, 2);
        config(config -> config.setTabSide(TabSide.RIGHT));
        context.setScreen(NoteBook::new);
        context.waitTicks(20);
        driver.click(-5, 30);
        context.waitTicks(20);
        context.takeScreenshot("tabs-corner-left");
    }

    private void book(Consumer<BookbinderScreen> action) {
        context.runOnClient(client -> action.accept((BookbinderScreen) client.gui.screen()));
    }
}
