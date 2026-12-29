package me.tinyoverflow.bookbinder.example;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;
import me.tinyoverflow.bookbinder.api.BookIcon;
import me.tinyoverflow.bookbinder.api.SearchQuery;
import me.tinyoverflow.bookbinder.api.widget.ContextMenu.Entry;
import me.tinyoverflow.bookbinder.api.widget.ContextMenu;
import me.tinyoverflow.bookbinder.api.widget.TreeView;
import net.minecraft.network.chat.Component;

/** What {@code tree.xml} shows. */
public final class TreeModel {
    /** Something in the world, with everything that is inside of it. */
    public record Place(String name, boolean area, List<Place> inside) {
        /** How many places there are in an area, and in the areas in it. */
        public String count() { return area ? String.valueOf(all().filter(it -> !it.area).count()) : ""; }

        private Stream<Place> all() { return Stream.concat(Stream.of(this), inside.stream().flatMap(Place::all)); }
    }

    private static Place area(String name, Place... inside) { return new Place(name, true, List.of(inside)); }
    private static Place place(String name) { return new Place(name, false, List.of()); }

    public final List<Place> places = List.of(
        area("Overworld", area("Harbor", place("Lighthouse"), place("Shipyard"), place("Fish market")), area("Old town", place("Library"), place("Town hall")), place("Windmill")),
        area("Nether", place("Fortress"), place("Gold farm")),
        area("The End"),
        place("Spawn"));
    /** The tree adds and removes places. Kept in a static field, they would still be open the next time. */
    public final Set<Place> open = new HashSet<>();
    public SearchQuery query = SearchQuery.EMPTY;
    public Place selected;
    /** What the player has dragged last. A real page would now change its places. */
    public TreeView.Move<Place> moved;
    /** What the player has chosen in the menu last. */
    public String done;

    public void move(TreeView.Move<Place> move) { moved = move; }

    /** What the player can do with a place. */
    public void menu(ContextMenu.Opening<Place> menu) {
        if (menu.getValue() == null) return;
        menu.add(Entry.of(Component.literal("Rename"), () -> done = "Rename").withIcon(BookIcon.EDIT))
            .add(Entry.of(Component.literal("Move to"), places.stream().map(it -> Entry.of(Component.literal(it.name()), () -> done = "Move to " + it.name()).withEnabled(it::area)).toList()).withIcon(BookIcon.FOLDER))
            .add(Entry.of(Component.literal("Delete"), () -> done = "Delete").withIcon(BookIcon.DELETE).withRemoves().withLine());
    }

    public String getTitle() { return selected == null ? "Nothing selected" : selected.name(); }
}
