package me.tinyoverflow.bookbinder.example;

import java.util.List;
import me.tinyoverflow.bookbinder.api.BookIcon;
import me.tinyoverflow.bookbinder.api.BookPage;
import me.tinyoverflow.bookbinder.api.widget.ChoiceRow;
import me.tinyoverflow.bookbinder.api.widget.ColorRow;
import me.tinyoverflow.bookbinder.api.widget.Column;
import me.tinyoverflow.bookbinder.api.widget.ConfirmButton;
import me.tinyoverflow.bookbinder.api.widget.IconButton;
import me.tinyoverflow.bookbinder.api.widget.ItemRow;
import me.tinyoverflow.bookbinder.api.widget.Length;
import me.tinyoverflow.bookbinder.api.widget.NumberRange;
import me.tinyoverflow.bookbinder.api.widget.NumberRow;
import me.tinyoverflow.bookbinder.api.widget.PageTurner;
import me.tinyoverflow.bookbinder.api.widget.Row;
import me.tinyoverflow.bookbinder.api.widget.SliderRow;
import me.tinyoverflow.bookbinder.api.widget.SwitchRow;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/** Rows for settings and buttons. The widgets read and write your values, they do not keep them. */
final class InputPages {
    private enum Mode { NEXT, BEST, ALL, NONE }

    private boolean throughWalls = true;
    private boolean bookmarks;
    private Mode mode = Mode.BEST;
    private int distance = 64;
    private int seconds = 5;
    private int color = 0xd9883d;
    private Item icon = Items.DIAMOND;
    private boolean deleted;

    final BookPage left;
    final BookPage right;

    InputPages() {
        // A column arranges its widgets itself and scrolls if there are too many.
        var rows = new Column(4).setScrolling()
            .add(new SwitchRow(Component.literal("Through walls"), () -> throughWalls, value -> throughWalls = value))
            .add(new SwitchRow(Component.literal("Bookmarks"), () -> bookmarks, value -> bookmarks = value))
            .add(new ChoiceRow<>(Component.literal("Sort in"), List.of(Mode.values()), InputPages::name, () -> mode, value -> mode = value))
            .add(new SliderRow(Component.literal("Distance"), new NumberRange(16, 128, 8), value -> Component.literal(value + " blocks"), () -> distance, value -> distance = value))
            .add(new NumberRow(Component.literal("Duration"), new NumberRange(1, 60, 1), value -> Component.literal(value + " s"), () -> seconds, value -> seconds = value))
            .add(new ColorRow(Component.literal("Frame color"), () -> color, value -> color = value));
        left = BookPage.left(Component.literal("Rows"), rows);

        right = BookPage.right(Component.literal("Buttons"), new Column(12)
            .add(new ItemRow(Component.literal("Icon in the book"), () -> icon, value -> icon = value))
            .add(new Row(5)
                .add(new IconButton(BookIcon.RELOAD, Component.literal("Reload"), () -> {}))
                .add(new IconButton(BookIcon.SEARCH, Component.literal("Search"), () -> {}))
                .add(new IconButton(BookIcon.PLUS, Component.literal("Add"), () -> {}))
                .add(new IconButton(BookIcon.DELETE, Component.literal("Nothing to delete"), () -> {}).setEnabled(() -> false)))
            .add(new ConfirmButton(Component.literal("Delete everything"), Component.literal("Delete everything?"),
                Component.literal("This cannot be undone."), Component.literal("Delete"), () -> deleted = true).setEnabled(() -> !deleted).setWidth(Length.FILL))
            .add(new PageTurner(() -> 5, page -> {})));
    }

    private static Component name(Mode mode) {
        return Component.literal(switch (mode) {
            case NEXT -> "next chest";
            case BEST -> "best chest";
            case ALL -> "all chests";
            case NONE -> "off";
        });
    }
}
