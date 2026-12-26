package me.tinyoverflow.bookbinder.example;

import java.util.List;
import me.tinyoverflow.bookbinder.api.BookTab;
import me.tinyoverflow.bookbinder.api.BookbinderScreen;
import me.tinyoverflow.bookbinder.api.xml.XmlPage;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Pages from XML that share one model: what you choose on one side decides about the other. */
public class StockBook extends BookbinderScreen {
    public final StockModel model = new StockModel();
    public final XmlPage left = XmlPage.left(id("stock"), model);
    public final XmlPage right = XmlPage.right(id("places"), model);
    public final XmlPage table = XmlPage.left(id("table"), model);

    public StockBook() {
        super(Component.literal("Stock"));
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath("bookbinder-example", path);
    }

    @Override
    protected List<BookTab> tabs() {
        return List.of(
            new BookTab(id("stock"), Component.literal("Stock"), () -> new ItemStack(Items.SPYGLASS), left, right),
            new BookTab(id("table"), Component.literal("Table"), () -> new ItemStack(Items.MAP), table, XmlPage.right(id("table_settings"), model)));
    }
}
