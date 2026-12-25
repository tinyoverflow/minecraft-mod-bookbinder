package me.tinyoverflow.bookbinder.example;

import java.util.List;
import me.tinyoverflow.bookbinder.api.Area;
import me.tinyoverflow.bookbinder.api.BookIcon;
import me.tinyoverflow.bookbinder.api.BookPage;
import me.tinyoverflow.bookbinder.api.widget.ChoiceRow;
import me.tinyoverflow.bookbinder.api.widget.ColorRow;
import me.tinyoverflow.bookbinder.api.widget.ConfirmButton;
import me.tinyoverflow.bookbinder.api.widget.IconButton;
import me.tinyoverflow.bookbinder.api.widget.ItemRow;
import me.tinyoverflow.bookbinder.api.widget.NumberRange;
import me.tinyoverflow.bookbinder.api.widget.NumberRow;
import me.tinyoverflow.bookbinder.api.widget.PageTurner;
import me.tinyoverflow.bookbinder.api.widget.SliderRow;
import me.tinyoverflow.bookbinder.api.widget.SwitchRow;
import me.tinyoverflow.bookbinder.api.widget.Column;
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
        // A column arranges its widgets itself and scrolls if there are too many. Their own positions do not matter.
        var rows = new Column(new Area(14, 32, 176, 172), 4).setScrolling()
            .add(new SwitchRow(0, 0, Component.literal("Through walls"), () -> throughWalls, value -> throughWalls = value))
            .add(new SwitchRow(0, 0, Component.literal("Bookmarks"), () -> bookmarks, value -> bookmarks = value))
            .add(new ChoiceRow<>(0, 0, Component.literal("Sort in"), List.of(Mode.values()), InputPages::name, () -> mode, value -> mode = value))
            .add(new SliderRow(0, 0, Component.literal("Distance"), new NumberRange(16, 128, 8), value -> Component.literal(value + " blocks"), () -> distance, value -> distance = value))
            .add(new NumberRow(0, 0, Component.literal("Duration"), new NumberRange(1, 60, 1), value -> Component.literal(value + " s"), () -> seconds, value -> seconds = value))
            .add(new ColorRow(0, 0, Component.literal("Frame color"), () -> color, value -> color = value));
        left = new WidgetPage("Rows", 101, List.of(rows));

        // Without a column you choose the positions. The right page starts at x 206 and is 176 wide.
        right = new WidgetPage("Buttons", 294, List.of(
            new ItemRow(206, 32, Component.literal("Icon in the book"), () -> icon, value -> icon = value),
            new IconButton(206, 64, BookIcon.RELOAD, Component.literal("Reload"), () -> {}),
            new IconButton(227, 64, BookIcon.SEARCH, Component.literal("Search"), () -> {}),
            new IconButton(248, 64, BookIcon.PLUS, Component.literal("Add"), () -> {}),
            new IconButton(269, 64, BookIcon.DELETE, Component.literal("Nothing to delete"), () -> {}).setEnabled(() -> false),
            new ConfirmButton(new Area(206, 96, 176, 17), Component.literal("Delete everything"), Component.literal("Delete everything?"),
                Component.literal("This cannot be undone."), Component.literal("Delete"), () -> deleted = true).setEnabled(() -> !deleted),
            new PageTurner(206, 128, 176, () -> 5, page -> {})));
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
