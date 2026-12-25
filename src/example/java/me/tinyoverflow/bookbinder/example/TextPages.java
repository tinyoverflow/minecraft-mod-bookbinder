package me.tinyoverflow.bookbinder.example;

import me.tinyoverflow.bookbinder.api.BookPage;
import me.tinyoverflow.bookbinder.api.ButtonStyle;
import me.tinyoverflow.bookbinder.api.widget.ColorRow;
import me.tinyoverflow.bookbinder.api.widget.Column;
import me.tinyoverflow.bookbinder.api.widget.ItemIcon;
import me.tinyoverflow.bookbinder.api.widget.Length;
import me.tinyoverflow.bookbinder.api.widget.Popover;
import me.tinyoverflow.bookbinder.api.widget.Row;
import me.tinyoverflow.bookbinder.api.widget.SwitchRow;
import me.tinyoverflow.bookbinder.api.widget.TextArea;
import me.tinyoverflow.bookbinder.api.widget.TextButton;
import me.tinyoverflow.bookbinder.api.widget.TextInput;
import me.tinyoverflow.bookbinder.api.widget.TextLine;
import me.tinyoverflow.bookbinder.api.widget.TextRow;
import me.tinyoverflow.bookbinder.api.widget.TextStyle;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Text fields, arranged with rows and columns. Nothing has a position of its own. */
final class TextPages {
    private static final ItemStack ICON = new ItemStack(Items.COPPER_INGOT);

    private String name = "Smeltery";
    private String description = "Copper and iron for the roof.";
    private String title = "Shopping list";
    private String notes = "64 glass\n32 oak logs\nGlowstone for the cellar";
    private boolean extraRow = true;
    private int color = 0x3d7bd0;
    private boolean pinned;

    final BookPage left = BookPage.left(text("Input"), new Column(4)
        .add(new TextRow(text("Name"), () -> name, value -> name = value).setHint(() -> text("Name")).setMaxLength(32))
        .add(new TextLine(text("Description")))
        // Grows from three to six lines, then it scrolls.
        .add(new TextArea(text("Describe it briefly"), () -> description, value -> description = value).setMaxLength(120))
        .add(new SwitchRow(text("Extra row"), () -> extraRow, value -> extraRow = value))
        // Any widgets can stand on a note, even some that open another one.
        .add(new TextButton(text("Style"), ButtonStyle.NORMAL, new Popover(new Column(4)
            .add(new ColorRow(text("Color"), () -> color, value -> color = value))
            .add(new SwitchRow(text("Pinned"), () -> pinned, value -> pinned = value))))));

    final BookPage right = BookPage.right(text("Notes"), new Column(4)
        .add(new Row(5)
            .add(new ItemIcon(() -> ICON))
            .add(new TextInput(text("Title"), () -> title, value -> title = value)))
        // Takes whatever the others leave over.
        .add(new TextArea(text("Write a note"), () -> notes, value -> notes = value).setMaxLength(300).setHeight(Length.FILL))
        .add(new TextLine(text("This row can disappear.")).setStyle(TextStyle.MUTED).setVisible(() -> extraRow))
        .add(new Row(4)
            .add(new TextLine(() -> text(notes.lines().count() + " lines")).setStyle(TextStyle.MUTED).setWidth(Length.FILL))
            .add(new TextButton(text("Clear"), ButtonStyle.NORMAL, () -> notes = ""))));

    private static Component text(String text) {
        return Component.literal(text);
    }
}
