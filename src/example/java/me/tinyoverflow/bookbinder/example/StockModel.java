package me.tinyoverflow.bookbinder.example;

import java.util.List;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import me.tinyoverflow.bookbinder.api.SearchQuery;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Behind stock.xml and places.xml: items as tiles, as a list while searching, and where they are. */
public class StockModel {
    public record Place(String name, int distance, int amount) {}
    public record World(String name, List<Place> places) {}
    public record Found(ItemStack item, String name, int amount, List<World> worlds) {
        public String shortAmount() { return amount < 1000 ? "" + amount : amount / 1000 + "k"; }
        public Place nearest() { return worlds.getFirst().places().getFirst(); }
    }

    private final List<Found> all;
    private SearchQuery query = SearchQuery.EMPTY;
    private List<Found> found;
    private Found selected;
    public Place place;
    public Place marked;

    // For table.xml
    public boolean frame;
    public boolean headerLine = true;
    public boolean rowLines;
    public boolean columnLines;
    public Found selectedRow;

    public StockModel() {
        var items = BuiltInRegistries.ITEM.stream().filter(it -> it != Items.AIR).limit(1000).toList();
        all = IntStream.range(0, items.size()).mapToObj(i -> found(items.get(i), 40_000 / (i + 1))).toList();
        setQuery(query);
    }

    private static Found found(Item item, int amount) {
        var stack = new ItemStack(item);
        var here = Stream.of(12, 40, 96).map(it -> new Place("Storage " + it, it, amount / 4)).toList();
        return new Found(stack, stack.getHoverName().getString(), amount, List.of(new World("Overworld", here), new World("Nether", List.of(new Place("Barrel", 20, amount / 4)))));
    }

    public SearchQuery getQuery() { return query; }
    public void setQuery(SearchQuery query) {
        this.query = query;
        found = all.stream().filter(it -> query.matches(it.name())).toList();
        setSelected(found.isEmpty() ? null : found.getFirst());
    }

    public Found getSelected() { return selected; }
    public void setSelected(Found selected) {
        this.selected = selected;
        place = selected == null ? null : selected.worlds().getFirst().places().getFirst();
    }

    public List<Found> getRows() { return all.subList(0, 100); }
    public List<Found> getFound() { return found; }
    public boolean isSearching() { return !query.isEmpty(); }
    public boolean hasPlace() { return place != null; }
    public void open(Place place) {}
    public void mark(Place place) { marked = place; }
}
