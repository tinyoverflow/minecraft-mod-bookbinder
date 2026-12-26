package me.tinyoverflow.bookbinder.internal;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.function.Function;

/** How a player has arranged the tabs of a book. Both lists can contain ids that no longer exist. */
public record TabOrder(List<String> order, Set<String> hidden) {
    public static final TabOrder NONE = new TabOrder(List.of(), Set.of());

    public TabOrder {
        order = List.copyOf(order);
        hidden = Set.copyOf(hidden);
    }

    /** All in the order of the player. New ones are at the end. */
    public <T> List<T> sort(List<T> all, Function<T, String> id) {
        var sorted = new ArrayList<>(all);
        sorted.sort(Comparator.comparingInt(it -> {
            int index = order.indexOf(id.apply(it));
            return index < 0 ? Integer.MAX_VALUE : index;
        }));
        return sorted;
    }

    /** Only the visible ones. At least one always is. */
    public <T> List<T> arrange(List<T> all, Function<T, String> id) {
        List<T> sorted = sort(all, id);
        List<T> visible = sorted.stream().filter(it -> !hidden.contains(id.apply(it))).toList();
        return visible.isEmpty() && !sorted.isEmpty() ? List.of(sorted.getFirst()) : visible;
    }
}
