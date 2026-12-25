package me.tinyoverflow.bookbinder.example;

import java.util.List;
import me.tinyoverflow.bookbinder.api.BookPage;
import me.tinyoverflow.bookbinder.api.BookTab;
import me.tinyoverflow.bookbinder.api.BookbinderScreen;
import me.tinyoverflow.bookbinder.api.xml.XmlPage;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Shows every widget. Every tab has a class of its own, copy what you need. */
public class ExampleBook extends BookbinderScreen {
    public final SettingsModel settings = new SettingsModel();
    public final ChestModel chests = new ChestModel();

    public ExampleBook() {
        super(Component.literal("Example"));
    }

    @Override
    protected List<BookTab> tabs() {
        var input = new InputPages();
        var lists = new ListPages();
        var display = new DisplayPages();
        var text = new TextPages();
        return List.of(
            tab("input", "Input", new ItemStack(Items.COMPARATOR), input.left, input.right),
            tab("lists", "Lists", new ItemStack(Items.SPYGLASS), lists.left, lists.right),
            tab("display", "Display", new ItemStack(Items.PAINTING), display.left, display.right),
            tab("toasts", "Toasts", new ItemStack(Items.BELL), BookPage.EMPTY, new ToastsPage().page),
            // Both pages stand in assets/bookbinder-example/bookbinder. F3+T loads them again.
            tab("xml", "XML", new ItemStack(Items.WRITABLE_BOOK), XmlPage.left(id("settings"), settings), XmlPage.right(id("chests"), chests)),
            tab("text", "Text", new ItemStack(Items.FEATHER), text.left, text.right));
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath("bookbinder-example", path);
    }

    private static BookTab tab(String id, String title, ItemStack icon, BookPage left, BookPage right) {
        return new BookTab(id(id), Component.literal(title), () -> icon, left, right);
    }
}
