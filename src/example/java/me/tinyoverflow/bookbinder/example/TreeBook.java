package me.tinyoverflow.bookbinder.example;

import java.util.List;
import me.tinyoverflow.bookbinder.api.BookPage;
import me.tinyoverflow.bookbinder.api.BookTab;
import me.tinyoverflow.bookbinder.api.BookbinderScreen;
import me.tinyoverflow.bookbinder.api.xml.XmlPage;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** A book with a single page, on which entries have others inside. */
public class TreeBook extends BookbinderScreen {
    public final TreeModel model = new TreeModel();

    public TreeBook() {
        super(Component.literal("Tree"));
    }

    @Override
    protected List<BookTab> tabs() {
        return List.of(new BookTab(NoteBook.id("tree"), Component.literal("Tree"), () -> new ItemStack(Items.OAK_SAPLING), XmlPage.left(NoteBook.id("tree"), model), BookPage.EMPTY));
    }
}
