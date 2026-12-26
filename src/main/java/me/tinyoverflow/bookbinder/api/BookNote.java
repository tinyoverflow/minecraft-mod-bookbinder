package me.tinyoverflow.bookbinder.api;

import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.function.ToIntFunction;
import me.tinyoverflow.bookbinder.api.widget.BookWidget;
import net.minecraft.network.chat.Component;

/**
 * A stack of notes that looks out from behind the book, for explanations and pictures. Give it to a page with {@link BookPage#withNote}.
 * There is one sheet for every entry of a list, and the one of the selected entry is on top. In small windows only a corner of the paper is visible until
 * the player clicks it, so nothing important should stand only there.
 *
 * <p>A book makes room for the note when it opens, if any of its pages has one.
 */
public final class BookNote<T> {
    private final Supplier<? extends List<T>> sheets;
    private final Supplier<? extends T> selected;
    private final Function<? super T, ? extends BookWidget> content;
    private Function<? super T, Component> title = sheet -> null;
    private Supplier<SearchQuery> query = () -> SearchQuery.EMPTY;
    private BooleanSupplier visible = () -> true;
    private ToIntFunction<? super T> position;

    /**
     * @param sheets one entry for each sheet, compared with {@code equals}. Without entries there is no note
     * @param selected whose sheet is on top. With null or something unknown it is the first one, a good place for a general explanation
     * @param content creates what stands on a sheet, whenever it comes to the top. Use a column with {@code setScrolling} for longer texts
     */
    public BookNote(Supplier<? extends List<T>> sheets, Supplier<? extends T> selected, Function<? super T, ? extends BookWidget> content) {
        this.sheets = sheets;
        this.selected = selected;
        this.content = content;
    }

    /** A single sheet. The title can be null. */
    public static BookNote<?> of(Component title, BookWidget content) {
        return new BookNote<>(() -> List.of(content), () -> null, it -> it).setTitle(it -> title);
    }

    /** The heading of a sheet, null for none. */
    public BookNote<T> setTitle(Function<? super T, Component> title) {
        this.title = title;
        return this;
    }

    /** Highlights in the title what was searched for. */
    public BookNote<T> setQuery(Supplier<SearchQuery> query) {
        this.query = query;
        return this;
    }

    /** If not, the stack moves behind the book. Depend on the page and not on the mouse, otherwise it moves all the time. */
    public BookNote<T> setVisible(BooleanSupplier visible) {
        this.visible = visible;
        return this;
    }

    /**
     * Where a sheet is among all that this note will ever show. It decides whether the stack turns forward or back, and how the paper is crumpled.
     * Only needed if the list is just a part of them, otherwise it is the position in the list.
     */
    public BookNote<T> setPosition(ToIntFunction<? super T> position) {
        this.position = position;
        return this;
    }

    /**
     * The sheet on top.
     *
     * @param position larger than for sheets that come before it
     * @param left how many sheets there are with all below it
     */
    record Sheet(BookNote<?> note, Object entry, int position, int left, BookWidget content, Supplier<Component> title, Supplier<SearchQuery> query) {
        boolean isSame(Sheet other) {
            return other != null && note == other.note && entry.equals(other.entry);
        }
    }

    /** What is on top now, null without a note. Keeps the widgets of {@code before} if it is the same sheet. */
    Sheet top(Sheet before, int offset) {
        if (!visible.getAsBoolean()) return null;
        List<T> all = sheets.get();
        if (all.isEmpty()) return null;
        T wanted = selected.get();
        // Some lists throw if they are asked for null.
        int index = wanted == null ? 0 : Math.max(0, all.indexOf(wanted));
        T entry = all.get(index);
        boolean same = before != null && before.note == this && before.entry.equals(entry);
        return new Sheet(this, entry, offset + (position == null ? index : position.applyAsInt(entry)), all.size() - index,
            same ? before.content : content.apply(entry), () -> title.apply(entry), query);
    }
}
