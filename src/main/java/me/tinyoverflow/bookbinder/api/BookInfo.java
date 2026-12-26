package me.tinyoverflow.bookbinder.api;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/** Describes a book without creating it, for the settings of its tabs. */
public final class BookInfo {
    /** A tab with the same id as in the book. */
    public static final class Tab {
        private final Identifier id;
        private final Component title;

        private Tab(Identifier id, Component title) {
            this.id = Objects.requireNonNull(id, "The tab needs an id");
            this.title = Objects.requireNonNull(title, "The tab needs a title");
        }

        public Identifier getId() { return id; }

        public Component getTitle() { return title; }
    }

    private final Identifier id;
    private final Component title;
    private final List<Tab> tabs;

    private BookInfo(Identifier id, Component title, List<Tab> tabs) {
        this.id = Objects.requireNonNull(id, "The book needs an id");
        this.title = Objects.requireNonNull(title, "The book needs a title");
        this.tabs = tabs;
    }

    /** @param id the same as {@link BookbinderScreen#getBookId} */
    public static BookInfo of(Identifier id, Component title) {
        return new BookInfo(id, title, List.of());
    }

    /** One more tab, in the same order as in the book. */
    public BookInfo withTab(Identifier id, Component title) {
        var all = new ArrayList<>(tabs);
        all.add(new Tab(id, title));
        return new BookInfo(this.id, this.title, List.copyOf(all));
    }

    public Identifier getId() { return id; }

    public Component getTitle() { return title; }

    public List<Tab> getTabs() { return tabs; }
}
