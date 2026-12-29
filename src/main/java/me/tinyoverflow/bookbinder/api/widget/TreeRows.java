package me.tinyoverflow.bookbinder.api.widget;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.Function;
import java.util.function.Predicate;
import me.tinyoverflow.bookbinder.api.SearchQuery;

/** Which entries of a tree are below each other. */
final class TreeRows {
    /** Nobody can see that much, but something could be inside of itself. */
    static final int DEEPEST = 64;

    /** @param depth in how many others it is */
    record Row<T>(T value, TreeView.Node node, int depth, boolean branch) {}

    private TreeRows() {}

    /**
     * Without a search, what is in open entries. While the player searches, everything that was found and what is around it.
     *
     * @param open whether the inside of an entry is shown
     */
    static <T> List<Row<T>> of(Collection<T> roots, Function<T, ? extends Collection<T>> children, Function<T, TreeView.Node> look, Predicate<T> open, SearchQuery query) {
        var rows = new ArrayList<Row<T>>();
        if (query.isEmpty()) addOpen(rows, roots, children, look, open, 0);
        else addFound(rows, roots, children, look, query, 0);
        return rows;
    }

    private static <T> void addOpen(List<Row<T>> rows, Collection<T> values, Function<T, ? extends Collection<T>> children, Function<T, TreeView.Node> look, Predicate<T> open, int depth) {
        for (T it : values) {
            var node = look.apply(it);
            var inside = children.apply(it);
            rows.add(new Row<>(it, node, depth, node.isBranch() || !inside.isEmpty()));
            if (depth < DEEPEST && open.test(it)) addOpen(rows, inside, children, look, open, depth + 1);
        }
    }

    /** Whether there was anything. */
    private static <T> boolean addFound(List<Row<T>> rows, Collection<T> values, Function<T, ? extends Collection<T>> children, Function<T, TreeView.Node> look, SearchQuery query, int depth) {
        int before = rows.size();
        for (T it : values) {
            var node = look.apply(it);
            var inside = children.apply(it);
            int at = rows.size();
            rows.add(new Row<>(it, node, depth, node.isBranch() || !inside.isEmpty()));
            boolean found = depth < DEEPEST && addFound(rows, inside, children, look, query, depth + 1);
            if (!found && !query.matches(node.getTitle().getString())) rows.remove(at);
        }
        return rows.size() > before;
    }
}
