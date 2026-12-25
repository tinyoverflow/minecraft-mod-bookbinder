package me.tinyoverflow.bookbinder.example;

import java.util.ArrayList;
import java.util.List;
import me.tinyoverflow.bookbinder.api.SearchQuery;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/** What {@code chests.xml} shows. Bindings read public fields, getters and records, and call public methods. */
public final class ChestModel {
    public record Chest(String name, String kind, int amount, Item icon) {
        public double share() { return amount / 1728.0; }
    }

    /** The search field writes into it. */
    public SearchQuery query = SearchQuery.EMPTY;
    /** The list writes into it. */
    public Chest selected;

    private final List<Chest> chests = new ArrayList<>(List.of(
        new Chest("Armory", "Chest", 318, Items.DIAMOND_SWORD),
        new Chest("Pantry", "Barrel", 1284, Items.BREAD),
        new Chest("Redstone", "Chest", 1600, Items.REDSTONE),
        new Chest("Barn", "Barrel", 1032, Items.WHEAT),
        new Chest("Harbor", "Chest", 9, Items.OAK_BOAT)));

    public String getTitle() {
        return selected == null ? "Chests" : selected.name();
    }

    /** Asked with every frame, so nothing has to report changes. */
    public List<Chest> getFound() {
        return chests.stream().filter(it -> query.matches(it.name(), it.kind())).toList();
    }

    public int getCount() {
        return getFound().size();
    }

    public boolean hasSelection() {
        return selected != null;
    }

    public void clear(Chest chest) {
        selected = new Chest(chest.name(), chest.kind(), 0, chest.icon());
        chests.set(chests.indexOf(chest), selected);
    }
}
