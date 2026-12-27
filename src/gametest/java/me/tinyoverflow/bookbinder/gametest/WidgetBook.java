package me.tinyoverflow.bookbinder.gametest;

import java.util.ArrayList;
import java.util.List;
import me.tinyoverflow.bookbinder.api.Area;
import me.tinyoverflow.bookbinder.api.BookColor;
import me.tinyoverflow.bookbinder.api.BookIcon;
import me.tinyoverflow.bookbinder.api.BookPage;
import me.tinyoverflow.bookbinder.api.BookTab;
import me.tinyoverflow.bookbinder.api.BookbinderScreen;
import me.tinyoverflow.bookbinder.api.ButtonStyle;
import me.tinyoverflow.bookbinder.api.Pen;
import me.tinyoverflow.bookbinder.api.SegmentedBar;
import me.tinyoverflow.bookbinder.api.widget.Align;
import me.tinyoverflow.bookbinder.api.widget.BookOverlay;
import me.tinyoverflow.bookbinder.api.widget.BookWidget;
import me.tinyoverflow.bookbinder.api.widget.ChoiceRow;
import me.tinyoverflow.bookbinder.api.widget.ChoiceSheet;
import me.tinyoverflow.bookbinder.api.widget.ColorPicker;
import me.tinyoverflow.bookbinder.api.widget.ColorRow;
import me.tinyoverflow.bookbinder.api.widget.ConfirmButton;
import me.tinyoverflow.bookbinder.api.widget.EntryView;
import me.tinyoverflow.bookbinder.api.widget.IconButton;
import me.tinyoverflow.bookbinder.api.widget.ItemGrid;
import me.tinyoverflow.bookbinder.api.widget.ItemPicker;
import me.tinyoverflow.bookbinder.api.widget.ItemRow;
import me.tinyoverflow.bookbinder.api.widget.Length;
import me.tinyoverflow.bookbinder.api.widget.NumberField;
import me.tinyoverflow.bookbinder.api.widget.NumberRange;
import me.tinyoverflow.bookbinder.api.widget.NumberRow;
import me.tinyoverflow.bookbinder.api.widget.PageTurner;
import me.tinyoverflow.bookbinder.api.widget.Popover;
import me.tinyoverflow.bookbinder.api.widget.SearchField;
import me.tinyoverflow.bookbinder.api.widget.Row;
import me.tinyoverflow.bookbinder.api.widget.SegmentBar;
import me.tinyoverflow.bookbinder.api.widget.SliderRow;
import me.tinyoverflow.bookbinder.api.widget.SortField;
import me.tinyoverflow.bookbinder.api.widget.SortOrder;
import me.tinyoverflow.bookbinder.api.widget.SwitchRow;
import me.tinyoverflow.bookbinder.api.widget.TextArea;
import me.tinyoverflow.bookbinder.api.widget.TextButton;
import me.tinyoverflow.bookbinder.api.widget.TextInput;
import me.tinyoverflow.bookbinder.api.widget.TextRow;
import me.tinyoverflow.bookbinder.api.widget.Column;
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
    final Column column = new Column(new Area(206, 104, 176, 100), 4).setScrolling();
    final List<String> columnChoices = new ArrayList<>(List.of("x", "x", "x", "x", "x", "x", "x", "x"));

    final SearchField search = new SearchField(new Area(14, 29, 176, 16), text("Search"), query -> {})
        .setSorting(List.of(SortField.of(text("Name")), SortField.of(text("Amount")).withDescendingFirst()), () -> order, value -> order = value);
    BookOverlay sortNote() { return search.getChildren().getLast().getOverlay(); }
    final EntryView<String> list = new EntryView<>(new Area(14, 50, 176, 100), it -> EntryView.Entry.of(text(it)).withLine(text("Line")), value -> entry = value);
    final ItemGrid grid = new ItemGrid(new Area(206, 30, 176, 100), index -> slot = index);

    String name = "";
    String note = "";
    boolean noted = true;
    final TextRow nameRow = new TextRow(text("Name"), () -> name, value -> name = value).setMaxLength(8);
    final TextArea noteArea = new TextArea(text("Note"), () -> note, value -> note = value).setMaxLength(400);
    final Column texts = new Column(new Area(14, 30, 176, 172), 4).add(nameRow).add(noteArea.setVisible(() -> noted));
    final String[] many = {"", "", "", "", "", ""};
    final Column manyAreas = new Column(new Area(206, 30, 176, 172), 4).setScrolling();

    int entered;
    final TextInput noteName = new TextInput(text("Name"), () -> name, value -> name = value).setEnter(() -> entered++);
    final ChoiceRow<String> noteChoice = new ChoiceRow<>(text("Choice"), List.of("a", "b", "c"), WidgetBook::text, () -> choice, value -> choice = value);
    final Popover popover = new Popover(new Column(4).add(noteName).add(noteChoice).add(new TextArea(text("Note"), () -> note, value -> note = value)));
    final TextButton opener = new TextButton(text("Open"), ButtonStyle.NORMAL, popover);
    final ColorPicker colorPicker = new ColorPicker(text("Color"), () -> color, value -> color = value);
    final ItemPicker itemPicker = new ItemPicker(() -> chosen, value -> chosen = value);

    int small = 100;
    String sheet = "b";
    int asked;
    Item added;
    final NumberField smallNumber = new NumberField(text("Small"), new NumberRange(1, 999, 1), () -> small, value -> small = value).setBigStep(64, () -> text("With shift 64"));
    final IconButton sheetOpener = new IconButton(BookIcon.CORNERS, () -> text("Choose"),
        ChoiceSheet.of(() -> new Area(14, 60, 176, 0), Align.CENTER, () -> List.of("a", "b", "c"), WidgetBook::text, it -> text("More about " + it), it -> it.equals(sheet), it -> sheet = it)).setActive(() -> true);
    final IconButton asker = new IconButton(BookIcon.DELETE, () -> text("Delete"), ConfirmButton.question(() -> text("Delete?"), () -> text("All of it."), () -> text("Yes"), () -> asked++)).setRemoves();
    final Popover adder = new Popover(new ItemPicker(() -> null, item -> {
        added = item;
        adder().close();
        focus(smallNumber);
    }).setHint(() -> text("Add")).setChosen(item -> item == Items.STONE || item == Items.GRANITE)).setPadding(7).setPlace(() -> new Area(206, 26, 176, 178));
    private Popover adder() { return adder; }
    final SegmentBar segments = new SegmentBar(() -> List.of(new SegmentedBar.Segment(.3, BookColor.BLUE), new SegmentedBar.Segment(.2, BookColor.GREEN), new SegmentedBar.Segment(small / 1000.0, BookColor.GOLD)));

    WidgetBook() {
        super(Component.empty());
        for (int i = 0; i < many.length; i++) {
            int index = i;
            manyAreas.add(new TextArea(text("Note " + i), () -> many[index], value -> many[index] = value));
        }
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
            tab("lists", new Page(List.of(search, list)), new Page(List.of(grid))),
            tab("texts", new Page(List.of(texts)), new Page(List.of(manyAreas))),
            tab("notes", new Page(List.of(new Column(new Area(14, 30, 176, 172), 4).add(opener).add(colorPicker))), new Page(List.of(new Column(new Area(206, 30, 176, 172), 4).add(itemPicker.setHeight(Length.FILL).setWidth(Length.FILL))))),
            tab("small", new Page(List.of(new Column(new Area(14, 30, 176, 172), 4).add(smallNumber).add(segments).add(new Row(4).add(sheetOpener).add(asker).add(new IconButton(BookIcon.PLUS, () -> text("Add"), adder))))), new Page(List.of())));
    }

    private static BookTab tab(String id, BookPage left, BookPage right) {
        return new BookTab(Identifier.fromNamespaceAndPath("bookbinder-gametest", id), text(id), () -> ItemStack.EMPTY, left, right);
    }
}
