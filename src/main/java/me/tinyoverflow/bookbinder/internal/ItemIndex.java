package me.tinyoverflow.bookbinder.internal;

import java.util.Comparator;
import java.util.List;
import me.tinyoverflow.bookbinder.api.SearchQuery;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/** All items with their names, to search in them. */
public final class ItemIndex {
    public record Entry(Item item, String name, Identifier id) {}

    private record Rated(Entry entry, int rating) {}

    private static List<Entry> entries = List.of();
    private static String language;

    private ItemIndex() {}

    /** The best ones come first, of equally good ones the shortest, because more of it was typed. A colon in the text searches in the whole id, for example {@code create:}. */
    public static List<Entry> find(String text) {
        load();
        SearchQuery query = SearchQuery.of(text);
        if (query.isEmpty()) return entries;
        boolean wholeId = text.contains(":");
        return entries.stream()
            .map(it -> {
                var rating = wholeId ? query.rate(it.name, it.id.getPath(), it.id.toString()) : query.rate(it.name, it.id.getPath());
                return rating.isEmpty() ? null : new Rated(it, rating.getAsInt());
            })
            .filter(it -> it != null)
            .sorted(Comparator.comparingInt(Rated::rating).thenComparingInt(it -> it.entry.name.length()))
            .map(Rated::entry).toList();
    }

    private static void load() {
        String selected = Minecraft.getInstance().getLanguageManager().getSelected();
        if (selected.equals(language)) return;
        language = selected;
        entries = BuiltInRegistries.ITEM.stream().filter(it -> it != Items.AIR)
            .map(it -> new Entry(it, Component.translatable(it.getDescriptionId()).getString(), BuiltInRegistries.ITEM.getKey(it))).toList();
    }
}
