package me.tinyoverflow.bookbinder.gametest;

import java.util.ArrayList;
import java.util.List;
import me.tinyoverflow.bookbinder.api.Area;
import me.tinyoverflow.bookbinder.api.BookPage;
import me.tinyoverflow.bookbinder.api.BookTab;
import me.tinyoverflow.bookbinder.api.BookbinderScreen;
import me.tinyoverflow.bookbinder.api.ButtonStyle;
import me.tinyoverflow.bookbinder.api.Pen;
import me.tinyoverflow.bookbinder.api.widget.BookWidget;
import me.tinyoverflow.bookbinder.api.widget.ChoiceRow;
import me.tinyoverflow.bookbinder.api.widget.ColorRow;
import me.tinyoverflow.bookbinder.api.widget.ConfirmButton;
import me.tinyoverflow.bookbinder.api.widget.EntryList;
import me.tinyoverflow.bookbinder.api.widget.ItemGrid;
import me.tinyoverflow.bookbinder.api.widget.ItemRow;
import me.tinyoverflow.bookbinder.api.widget.NumberRange;
import me.tinyoverflow.bookbinder.api.widget.NumberRow;
import me.tinyoverflow.bookbinder.api.widget.PageTurner;
import me.tinyoverflow.bookbinder.api.widget.SearchField;
import me.tinyoverflow.bookbinder.api.widget.SliderRow;
import me.tinyoverflow.bookbinder.api.widget.SortField;
import me.tinyoverflow.bookbinder.api.widget.SortOrder;
import me.tinyoverflow.bookbinder.api.widget.SwitchRow;
import me.tinyoverflow.bookbinder.api.widget.TextButton;
import me.tinyoverflow.bookbinder.api.widget.WidgetColumn;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Every widget with values that the tests can read. */
class WidgetBook extends BookbinderScreen {
    boolean on;
    String choice = "b";
    int distance = 64;
    int distanceChanges;
    int number = 5;
    int color = 0x3366cc;
    Item chosen = Items.STONE;
    int confirmed;
    int disabledClicks;
    int pages = 3;
    int saved;
    int slot = -1;
    String entry = "";
    SortOrder order = new SortOrder(0, false);

    final SwitchRow toggle = new SwitchRow(14, 30, text("Switch"), () -> on, value -> on = value);
    final ChoiceRow<String> choices = new ChoiceRow<>(14, 54, text("Choice"), List.of("a", "b", "c"), WidgetBook::text, () -> choice, value -> choice = value);
    final SliderRow slider = new SliderRow(14, 78, text("Slider"), new NumberRange(16, 128, 8), value -> text(value + " blocks"), () -> distance, value -> {
        distance = value;
        distanceChanges++;
    });
    final NumberRow numbers = new NumberRow(14, 110, text("Number"), new NumberRange(1, 60, 1), value -> text(value + " s"), () -> number, value -> number = value);
    final ColorRow colors = new ColorRow(14, 134, text("Color with a title that is much too long"), () -> color, value -> color = value);
    final ItemRow item = new ItemRow(14, 158, text("Item"), () -> chosen, value -> chosen = value);
    final ConfirmButton confirm = new ConfirmButton(new Area(206, 30, 176, 17), text("Delete"), text("Delete?"), text("This text is long enough to need more than one line on the note."), text("Yes"), () -> confirmed++);
    final TextButton disabled = new TextButton(new Area(206, 54, 176, 17), text("Disabled"), ButtonStyle.PRIMARY, () -> disabledClicks++).setEnabled(() -> false);
    final PageTurner turner = new PageTurner(206, 78, 176, () -> pages, page -> {});
    final WidgetColumn column = new WidgetColumn(new Area(206, 104, 176, 100), 4);
    final List<String> columnChoices = new ArrayList<>(List.of("x", "x", "x", "x", "x", "x", "x", "x"));

    final SearchField search = new SearchField(new Area(14, 29, 176, 16), text("Search"), query -> {})
        .setSorting(List.of(new SortField(text("Name"), false), new SortField(text("Amount"), true)), () -> order, value -> order = value);
    final EntryList<String> list = new EntryList<>(new Area(14, 50, 176, 100), it -> EntryList.Entry.of(text(it)).withLine(text("Line")), value -> entry = value);
    final ItemGrid grid = new ItemGrid(new Area(206, 30, 176, 100), index -> slot = index);

    WidgetBook() {
        super(Component.empty());
        for (int i = 0; i < columnChoices.size(); i++) {
            int index = i;
            column.add(new ChoiceRow<>(0, 0, text("Row " + i), List.of("x", "y", "z"), WidgetBook::text, () -> columnChoices.get(index), value -> columnChoices.set(index, value)));
        }
    }

    @Override
    protected void closed() {
        saved = number;
    }

    static Component text(String text) {
        return Component.literal(text);
    }

    private record Page(List<BookWidget> widgets) implements BookPage {
        @Override
        public void draw(Pen pen, float delta) {}
    }

    @Override
    protected List<BookTab> tabs() {
        return List.of(
            tab("rows", new Page(List.of(toggle, choices, slider, numbers, colors, item)), new Page(List.of(confirm, disabled, turner, column))),
            tab("lists", new Page(List.of(search, list)), new Page(List.of(grid))));
    }

    private static BookTab tab(String id, BookPage left, BookPage right) {
        return new BookTab(Identifier.fromNamespaceAndPath("bookbinder-gametest", id), text(id), () -> ItemStack.EMPTY, left, right);
    }
}
