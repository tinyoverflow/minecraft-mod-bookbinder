package me.tinyoverflow.bookbinder.example;

import java.util.List;
import me.tinyoverflow.bookbinder.api.BookTab;
import me.tinyoverflow.bookbinder.api.BookbinderScreen;
import me.tinyoverflow.bookbinder.api.xml.XmlPage;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Two pages from XML that share one model: what you choose on the left decides about the right. */
public class StockBook extends BookbinderScreen {
    public final StockModel model = new StockModel();
    public final XmlPage left = XmlPage.left(id("stock"), model);
    public final XmlPage right = XmlPage.right(id("places"), model);

    public StockBook() {
        super(Component.literal("Stock"));
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath("bookbinder-example", path);
    }

    @Override
    protected List<BookTab> tabs() {
        return List.of(new BookTab(id("stock"), Component.literal("Stock"), () -> new ItemStack(Items.SPYGLASS), left, right));
    }
}
