package me.tinyoverflow.bookbinder.example;

import java.util.Comparator;
import java.util.List;
import java.util.stream.IntStream;
import me.tinyoverflow.bookbinder.api.BookPage;
import me.tinyoverflow.bookbinder.api.SearchQuery;
import me.tinyoverflow.bookbinder.api.widget.Column;
import me.tinyoverflow.bookbinder.api.widget.EntryView;
import me.tinyoverflow.bookbinder.api.widget.EntryView.Entry;
import me.tinyoverflow.bookbinder.api.widget.ItemGrid;
import me.tinyoverflow.bookbinder.api.widget.Length;
import me.tinyoverflow.bookbinder.api.widget.SearchField;
import me.tinyoverflow.bookbinder.api.widget.SortField;
import me.tinyoverflow.bookbinder.api.widget.SortOrder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** A list to search and sort in, and a grid of items. */
final class ListPages {
    private record Chest(String name, String kind, int distance, int items, Item icon) {}

    private static final List<Chest> CHESTS = List.of(
        new Chest("Armory", "Chest", 24, 318, Items.DIAMOND_SWORD),
        new Chest("Pantry", "Barrel", 31, 1284, Items.BREAD),
        new Chest("Redstone", "Chest", 40, 2176, Items.REDSTONE),
        new Chest("Barn", "Barrel", 58, 4032, Items.WHEAT),
        new Chest("Harbor", "Chest", 112, 9, Items.OAK_BOAT),
        new Chest("Library", "Shelf", 140, 96, Items.BOOK),
        new Chest("Forge", "Chest", 163, 412, Items.LAVA_BUCKET),
        new Chest("Mine", "Chest", 208, 730, Items.IRON_PICKAXE));
    private static final List<Comparator<Chest>> ORDERS = List.of(
        Comparator.comparing(Chest::name), Comparator.comparingInt(Chest::distance), Comparator.comparingInt(Chest::items));

    private final EntryView<Chest> list = new EntryView<>(ListPages::look, chest -> {});
    private SearchQuery query = SearchQuery.EMPTY;
    private SortOrder order = new SortOrder(1, false);

    final BookPage left;
    final BookPage right;

    ListPages() {
        var search = new SearchField(Component.literal("Search chests"), text -> {
            query = text;
            update();
        }).setSorting(List.of(
            SortField.of(Component.literal("Name")),
            SortField.of(Component.literal("Distance")),
            SortField.of(Component.literal("Amount")).withDescendingFirst()), () -> order, wanted -> {
                order = wanted;
                update();
            });
        update();
        left = BookPage.left(Component.literal("Search"), new Column(5)
            .add(search)
            .add(list.setHeight(Length.FILL)));

        var grid = new ItemGrid(index -> {});
        var items = BuiltInRegistries.ITEM.stream().filter(it -> it != Items.AIR).limit(120).toList();
        grid.setItems(IntStream.range(0, items.size()).mapToObj(i -> ItemGrid.Slot.of(new ItemStack(items.get(i), 1 + i * 37 % 64)).withHighlight(i == 12)).toList());
        right = BookPage.right(Component.literal("Items"), grid);
    }

    /** What to show is up to you, the list only draws it. */
    private void update() {
        var sorting = ORDERS.get(order.field());
        list.setQuery(query);
        list.setEntries(CHESTS.stream()
            .filter(it -> query.matches(it.name(), it.kind()))
            .sorted(order.descending() ? sorting.reversed() : sorting).toList());
    }

    private static Entry look(Chest chest) {
        return Entry.of(Component.literal(chest.name())).withIcon(chest.icon())
            .withLine(Component.literal(chest.kind() + " · " + chest.distance() + " blocks")).withNumber(String.valueOf(chest.items()));
    }
}
