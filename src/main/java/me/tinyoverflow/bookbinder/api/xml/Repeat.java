package me.tinyoverflow.bookbinder.api.xml;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;
import me.tinyoverflow.bookbinder.api.widget.Column;
import me.tinyoverflow.bookbinder.api.widget.Composite;
import me.tinyoverflow.bookbinder.api.xml.Attributes.BuiltEntry;

/** The same widgets for every entry of a list. */
final class Repeat extends Composite {
    private final Column column;
    private final Supplier<List<Object>> source;
    private final Function<Object, BuiltEntry> build;
    private List<Object> entries = List.of();
    /** One for each entry. */
    private List<BuiltEntry> built = List.of();

    Repeat(int gap, Supplier<List<Object>> source, Function<Object, BuiltEntry> build) {
        column = new Column(gap);
        this.source = source;
        this.build = build;
        setContent(column);
        update();
    }

    /** Entries that stay keep their widgets, so what the player is doing in them is not lost. */
    void update() {
        List<Object> now = source.get();
        if (!now.equals(entries)) {
            // The same entry can be there twice, but a widget only has one place.
            var before = new HashMap<Object, Deque<BuiltEntry>>();
            for (int i = 0; i < built.size(); i++) before.computeIfAbsent(entries.get(i), it -> new ArrayDeque<>()).add(built.get(i));
            built = now.stream().map(it -> {
                var known = before.get(it);
                return known == null || known.isEmpty() ? build.apply(it) : known.poll();
            }).toList();
            entries = now;
            column.setWidgets(built.stream().flatMap(it -> it.widgets().stream()).toList());
        }
        for (var entry : built) entry.updates().forEach(Runnable::run);
    }
}
