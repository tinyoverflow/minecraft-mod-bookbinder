package me.tinyoverflow.bookbinder.example;

import java.util.List;
import me.tinyoverflow.bookbinder.api.BookPage;
import me.tinyoverflow.bookbinder.api.BookTab;
import me.tinyoverflow.bookbinder.api.BookbinderScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Shows every widget. Each page is a class of its own, copy what you need. */
public class ExampleBook extends BookbinderScreen {
    public ExampleBook() {
        super(Component.literal("Example"));
    }

    @Override
    protected List<BookTab> tabs() {
        var input = new InputPages();
        var lists = new ListPages();
        var display = new DisplayPages();
        return List.of(
            tab("input", "Input", new ItemStack(Items.COMPARATOR), input.left, input.right),
            tab("lists", "Lists", new ItemStack(Items.SPYGLASS), lists.left, lists.right),
            tab("display", "Display", new ItemStack(Items.PAINTING), display.left, display.right),
            tab("toasts", "Toasts", new ItemStack(Items.BELL), BookPage.EMPTY, new ToastsPage()));
    }

    private static BookTab tab(String id, String title, ItemStack icon, BookPage left, BookPage right) {
        return new BookTab(Identifier.fromNamespaceAndPath("bookbinder-example", id), Component.literal(title), () -> icon, left, right);
    }
}
