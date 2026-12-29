package me.tinyoverflow.bookbinder.api.xml;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import me.tinyoverflow.bookbinder.api.Area;
import me.tinyoverflow.bookbinder.api.BookColor;
import me.tinyoverflow.bookbinder.api.widget.Align;
import me.tinyoverflow.bookbinder.api.widget.BookWidget;
import me.tinyoverflow.bookbinder.api.widget.Column;
import me.tinyoverflow.bookbinder.api.widget.DataGrid;
import me.tinyoverflow.bookbinder.api.widget.EntryView;
import me.tinyoverflow.bookbinder.api.widget.Popover;
import me.tinyoverflow.bookbinder.api.widget.SortOrder;
import me.tinyoverflow.bookbinder.api.widget.Spacer;
import me.tinyoverflow.bookbinder.api.widget.TreeView;
import net.minecraft.resources.Identifier;
import net.minecraft.network.chat.Component;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class XmlBuilderTest {
    public record Chest(String name, int amount) {}

    /** As mods like to hold their settings. */
    public static class Setting<T> {
        public T value;
        public Setting(T value) { this.value = value; }
        public T getAgain() { return value; }
        public void setAgain(T value) { this.value = value; }
        public void put(T value) { this.value = value; }
    }

    public static class Range extends Setting<Long> {
        public Range() { super(5L); }
    }

    public static class Names extends ArrayList<Chest> {}

    public static class Model {
        public final Setting<Boolean> on = new Setting<>(true);
        public final Setting<List<Chest>> stored = new Setting<>(new ArrayList<>(List.of(new Chest("Barrel", 2))));
        public final Range range = new Range();
        public final Names names = new Names();
        @SuppressWarnings("rawtypes") public final Setting raw = new Setting<>("a");
        public final Setting<?> wild = new Setting<>("a");
        public final Runnable failing = () -> { throw new IllegalStateException("Broken on purpose"); };
        public boolean open;
        public final int fixed = 3;
        public String text = "a";
        public double share = 0.5;
        public Align align = Align.START;
        public List<Chest> chests = new ArrayList<>(List.of(new Chest("Barrel", 2), new Chest("Chest", 5)));
        public List<?> unknown = List.of(new Chest("Barrel", 2));
        public Chest selected;
        public Chest missing;
        public String done = "";
        private int hidden = 1;
        private int amount = 7;
        private boolean closed;

        public int getAmount() { return amount; }
        public void setAmount(int amount) { this.amount = amount; }
        // As Kotlin does it.
        public boolean isClosed() { return closed; }
        public void setClosed(boolean closed) { this.closed = closed; }
        public int getBroken() { throw new IllegalStateException("Broken on purpose"); }
        public final int[] numbers = {3, 4};
        public void twice(String value) {}
        public void twice(Integer value) {}
        public void save() { done += "saved"; }
        public void delete(Chest chest) { done += chest == null ? "nothing" : chest.name(); }
        public void fail() { throw new IllegalStateException("Broken on purpose"); }
    }

    private static final Identifier PAGE = Identifier.fromNamespaceAndPath("test", "page");
    private static final List<Attributes> PROBES = new ArrayList<>();

    static {
        Elements.register(Identifier.fromNamespaceAndPath("test", "probe"), Element.widget("", a -> {
            PROBES.add(a);
            return new Spacer(1);
        }).with(Attribute.text("Text", ""), Attribute.number("Number", ""), Attribute.number("Change", "").writable(), Attribute.decimal("Decimal", ""), Attribute.flag("Flag", ""),
            Attribute.flag("Switch", "").writable(), Attribute.color("Color", ""), Attribute.command("Click", ""), Attribute.list("Items", ""), Attribute.command("Select", "").passesEntryOf("Items"),
            Attribute.choice("Align", Align.class, ""), Attribute.value("Selected", "").writable().passesEntryOf("Items"))
            .with("Entry", "Items", Element.part("").with(Attribute.text("Title", "").required())));
    }

    private final Map<String, String> files = new HashMap<>();
    private final Model model = new Model();

    @BeforeEach void clear() { PROBES.clear(); }

    private XmlBuilder.Page build(String content) {
        files.put("bookbinder/page.xml", "<Page xmlns=\"bookbinder\" xmlns:t=\"test\" Title=\"Title\">\n" + content + "\n</Page>");
        return builder().page(PAGE, Value.of(Model.class, () -> model));
    }

    private XmlBuilder builder() { return new XmlBuilder(id -> files.get(id.getPath()), id -> id.getPath().equals("chest")); }

    private void control(String name, String content) {
        files.put("bookbinder/" + name + ".xml", "<Control xmlns=\"bookbinder\" xmlns:t=\"test\">\n" + content + "\n</Control>");
    }

    private Attributes probe(String attributes) {
        build("<t:probe " + attributes + "/>");
        return PROBES.getLast();
    }

    @Test void buttonsOpenNotes() {
        var button = build("<TextButton Text=\"More\"><Popover Name=\"note\"><Spacer Size=\"3\"/><t:probe Text=\"{Binding text}\"/></Popover></TextButton>").content();
        var popover = assertInstanceOf(Popover.class, button.getOverlay());
        assertInstanceOf(Column.class, popover.getContent());
        assertEquals("a", PROBES.getLast().text("Text").get().getString());
        PROBES.clear();
        fails("<TextButton Text=\"More\"/>", "It needs either Click or a <Popover>");
        fails("<TextButton Text=\"More\" Click=\"{Binding save}\"><Popover/></TextButton>", "It needs either Click or a <Popover>");
        fails("<TextButton Text=\"More\"><Popover/><Popover/></TextButton>", "Only one <Popover>");
        fails("<TextButton Text=\"More\"><Popover><t:probe Text=\"{Binding wrong}\"/></Popover></TextButton>", "wrong");
    }

    private void fails(String content, String message) {
        var e = assertThrows(XmlException.class, () -> build(content));
        assertTrue(e.getMessage().contains(message), e.getMessage());
        assertTrue(e.getMessage().startsWith("assets/test/bookbinder/"), e.getMessage());
        assertTrue(PROBES.isEmpty(), "Nothing may be built if there is a mistake");
    }

    @Test void readsWrittenValues() {
        var a = probe("Text=\"{}{Hi}\" Number=\"5\" Decimal=\"0.25\" Flag=\"True\" Color=\"#102030\" Align=\"center\"");
        assertEquals("{Hi}", a.text("Text").get().getString());
        assertEquals(5, a.number("Number").getAsInt());
        assertEquals(0.25, a.decimal("Decimal").getAsDouble());
        assertTrue(a.flag("Flag").getAsBoolean());
        assertEquals(BookColor.of(0x102030), a.color("Color").get());
        assertEquals(Align.CENTER, a.choice("Align", Align.class));
        assertEquals("", a.text("Text").get().getString().substring(4));
    }

    @Test void readsTheNewestValueOfABinding() {
        var a = probe("Number=\"{Binding amount}\" Flag=\"{Binding !closed}\" Decimal=\"{Binding share}\" Text=\"{Binding text}\"");
        var number = a.number("Number");
        var flag = a.flag("Flag");
        assertEquals(7, number.getAsInt());
        assertTrue(flag.getAsBoolean());
        model.amount = 9;
        model.closed = true;
        model.text = "b";
        assertEquals(9, number.getAsInt());
        assertFalse(flag.getAsBoolean());
        assertEquals("b", a.text("Text").get().getString());
    }

    @Test void writesIntoFieldsAndSetters() {
        var a = probe("Change=\"{Binding amount}\" Switch=\"{Binding !open}\"");
        a.changeNumber("Change").accept(4);
        a.changeFlag("Switch").accept(false);
        assertEquals(4, model.amount);
        assertTrue(model.open);
        probe("Change=\"{Binding share}\"").changeNumber("Change").accept(2);
        assertEquals(2.0, model.share);
        probe("Switch=\"{Binding closed}\"").changeFlag("Switch").accept(true);
        assertTrue(model.closed);
    }

    @Test void followsPathsAndSurvivesNull() {
        var a = probe("Text=\"{Binding selected.name}\" Number=\"{Binding selected.amount}\"");
        assertEquals("", a.text("Text").get().getString());
        assertEquals(0, a.number("Number").getAsInt());
        model.selected = new Chest("Barrel", 2);
        assertEquals("Barrel", a.text("Text").get().getString());
        assertEquals(2, a.number("Number").getAsInt());
    }

    @Test void survivesAnExceptionInTheModel() {
        var a = probe("Number=\"{Binding broken}\" Click=\"{Binding fail}\"");
        assertEquals(0, a.number("Number").getAsInt());
        a.command("Click").run();
    }

    @Test void formatsAndTranslates() {
        assertEquals("7 chests, all", probe("Text=\"{Binding amount, Format='%s chests, all'}\"").text("Text").get().getString());
        assertEquals("some.key", probe("Text=\"{Text some.key}\"").text("Text").get().getString());
        assertEquals("some.key", probe("Text=\"{Binding Path=amount, Format=some.key}\"").text("Text").get().getString());
    }

    @Test void callsMethods() {
        probe("Click=\"{Binding save}\"").command("Click").run();
        assertEquals("saved", model.done);
        model.done = "";
        probe("Items=\"{Binding chests}\" Select=\"{Binding delete}\"").action("Select").accept(model.chests.get(1));
        assertEquals("Chest", model.done);
        model.done = "";
        model.selected = model.chests.get(0);
        probe("Click=\"{Binding delete, Parameter=selected}\"").command("Click").run();
        assertEquals("Barrel", model.done);
    }

    @Test void describesEntriesOfAList() {
        build("<t:probe Items=\"{Binding chests}\" Selected=\"{Binding selected}\"><Entry Title=\"{Binding name}\"/></t:probe>");
        var a = PROBES.getLast();
        var look = a.perEntry("Entry", e -> e.text("Title"));
        assertEquals(List.of("Barrel", "Chest"), a.list("Items").get().stream().map(it -> look.apply(it).getString()).toList());
        a.changeValue("Selected").accept(model.chests.get(1));
        assertSame(model.chests.get(1), model.selected);
        build("<t:probe Items=\"{Binding unknown}\"><Entry Title=\"{Binding name}\"/></t:probe>");
        assertEquals("Barrel", PROBES.getLast().perEntry("Entry", e -> e.text("Title")).apply(model.unknown.get(0)).getString());
    }

    @Test void repeatsWidgetsAndKeepsThem() {
        var page = builder();
        files.put("bookbinder/page.xml", "<Page xmlns=\"bookbinder\" xmlns:t=\"test\"><Repeat Items=\"{Binding chests}\"><t:probe Text=\"{Binding name}\" Number=\"{Binding $root.amount}\" Click=\"{Binding $root.delete, Parameter=.}\"/></Repeat></Page>");
        BookWidget repeat = page.page(PAGE, Value.of(Model.class, () -> model)).content();
        page.updates.forEach(Runnable::run);
        assertEquals(2, PROBES.size());
        assertEquals("Chest", PROBES.get(1).text("Text").get().getString());
        assertEquals(7, PROBES.get(1).number("Number").getAsInt());
        PROBES.get(1).command("Click").run();
        assertEquals("Chest", model.done);
        Column column = (Column) repeat.getChildren().getFirst();
        var second = column.getChildren().get(1);
        model.chests.removeFirst();
        model.chests.add(model.chests.getFirst());
        page.updates.forEach(Runnable::run);
        assertEquals(2, column.getChildren().size());
        assertSame(second, column.getChildren().getFirst());
        assertEquals(3, PROBES.size());
    }

    @Test void buildsEntriesOnlyWhenTheyAreVisible() {
        for (int i = 0; i < 1000; i++) model.chests.add(new Chest("Chest " + i, i));
        var page = builder();
        files.put("bookbinder/page.xml", "<Page xmlns=\"bookbinder\" xmlns:t=\"test\"><EntryView Items=\"{Binding chests}\" Columns=\"2\" EntryHeight=\"20\" Gap=\"0\" Selected=\"{Binding selected}\">"
            + "<Entry><t:probe Text=\"{Binding name}\" Number=\"{Binding $root.amount}\"/></Entry></EntryView></Page>");
        BookWidget grid = page.page(PAGE, Value.of(Model.class, () -> model)).content();
        grid.setArea(new Area(0, 0, 109, 39));
        page.updates.forEach(Runnable::run);
        assertEquals(4, PROBES.size());
        assertEquals(List.of("Barrel", "Chest", "Chest 0", "Chest 1"), PROBES.stream().map(it -> it.text("Text").get().getString()).toList());
        assertEquals(7, PROBES.get(1).number("Number").getAsInt());

        assertTrue(grid.click(60, 25, false));
        assertEquals("Chest 1", model.selected.name());
        assertFalse(grid.click(105, 25, false), "Next to the scroll bar is no entry");

        grid.getScroll().setOffset(10_000);
        page.updates.forEach(Runnable::run);
        assertEquals("Chest 999", PROBES.getLast().text("Text").get().getString());
        assertTrue(PROBES.size() <= 10, "Built: " + PROBES.size());

        model.chests.subList(2, model.chests.size()).clear();
        int built = PROBES.size();
        page.updates.forEach(Runnable::run);
        assertEquals(2, grid.getChildren().size());
        assertEquals(built, PROBES.size(), "Entries that stay keep their widgets");
    }

    @Test void findsMistakesInGrids() {
        fails("<EntryView Items=\"{Binding chests}\" Columns=\"2\"/>", "Several columns need widgets");
        fails("<EntryView Items=\"{Binding chests}\" Columns=\"0\"><Entry/></EntryView>", "at least 1");
        fails("<EntryView Items=\"{Binding chests}\" Columns=\"2\"><Entry><TextLine Text=\"{Binding nme}\"/></Entry></EntryView>", "Chest has no public part \"nme\"");
    }

    @Test void entriesOfListsCanBeMadeOfWidgets() {
        model.chests.add(new Chest("Crate", 3));
        var page = builder();
        files.put("bookbinder/page.xml", "<Page xmlns=\"bookbinder\" xmlns:t=\"test\"><EntryView Items=\"{Binding chests}\" Selected=\"{Binding selected}\" EntryHeight=\"30\">"
            + "<Entry Tooltip=\"{Binding name}\"><t:probe Text=\"{Binding name}\"/><t:probe Number=\"{Binding amount}\"/></Entry></EntryView></Page>");
        BookWidget list = page.page(PAGE, Value.of(Model.class, () -> model)).content();
        list.setArea(new Area(0, 0, 100, 90));
        page.updates.forEach(Runnable::run);
        assertEquals(6, PROBES.size());
        assertTrue(list.click(50, 65, false));
        assertEquals("Crate", model.selected.name());
    }

    public record Shelf(String name, boolean small) {}
    public static class Shelves {
        public final List<Shelf> shelves = List.of(new Shelf("a", true), new Shelf("b", true), new Shelf("c", true), new Shelf("d", false));
        public String opened = "";
        public void open(Shelf shelf) { opened += shelf.name(); }
    }

    private static final String GROUPS = "<Entry Group=\"{Binding small}\"><t:probe Text=\"{Binding name}\"/></Entry><GroupHeader><t:probe Flag=\"{Binding small}\"/><Spacer Size=\"9\"/></GroupHeader>";

    @Test void groupsHaveHeaders() {
        var shelves = new Shelves();
        var page = builder();
        files.put("bookbinder/page.xml", "<Page xmlns=\"bookbinder\" xmlns:t=\"test\"><EntryView Items=\"{Binding shelves}\" Columns=\"2\" EntryHeight=\"20\" DoubleClick=\"{Binding open}\">" + GROUPS + "</EntryView></Page>");
        @SuppressWarnings("unchecked") var view = (EntryView<Object>) page.page(PAGE, Value.of(Shelves.class, () -> shelves)).content();
        view.setArea(new Area(0, 0, 100, 200));
        page.updates.forEach(Runnable::run);
        assertEquals(6, view.getChildren().size());
        // Every group starts with a new row below its header.
        assertEquals(new Area(0, 10, 50, 20), view.getEntryArea(shelves.shelves.get(0)));
        assertEquals(new Area(50, 10, 50, 20), view.getEntryArea(shelves.shelves.get(1)));
        assertEquals(new Area(0, 30, 50, 20), view.getEntryArea(shelves.shelves.get(2)));
        assertEquals(new Area(0, 66, 50, 20), view.getEntryArea(shelves.shelves.get(3)));
        assertEquals(86, view.getContentHeight(100));
        assertFalse(view.click(10, 5, false), "A header is no entry");
        assertFalse(view.click(60, 35, false), "Nothing is next to the third one");

        assertTrue(view.click(10, 70, false));
        assertTrue(view.click(10, 15, true));
        assertEquals("", shelves.opened, "Two different entries are no double click");
        assertTrue(view.click(10, 15, true));
        assertTrue(view.click(10, 15, true));
        assertEquals("a", shelves.opened, "The third click starts again");
    }

    public record Folder(String name, List<Folder> inside) {
        @Override public boolean equals(Object other) { return other instanceof Folder it && it.name.equals(name); }
        @Override public int hashCode() { return name.hashCode(); }
    }
    public static class Folders {
        public List<Folder> folders = List.of(new Folder("a", List.of(new Folder("b", List.of(new Folder("c", List.of()))))), new Folder("d", List.of()));
        public final Set<Folder> open = new HashSet<>();
        public Folder selected;
        public String text = "";
    }

    private static List<String> names(TreeView<Folder> tree) { return tree.getEntries().stream().map(Folder::name).toList(); }

    @Test void treesOpenAndClose() {
        var folders = new Folders();
        var page = builder();
        files.put("bookbinder/page.xml", "<Page xmlns=\"bookbinder\"><TreeView Items=\"{Binding folders}\" Selected=\"{Binding selected}\" Open=\"{Binding open}\" Query=\"{Binding text}\" RowHeight=\"20\"><Node Title=\"{Binding name}\" Children=\"{Binding inside}\"/></TreeView></Page>");
        @SuppressWarnings("unchecked") var tree = (TreeView<Folder>) page.page(PAGE, Value.of(Folders.class, () -> folders)).content();
        tree.setArea(new Area(0, 0, 100, 40));
        page.updates.forEach(Runnable::run);
        assertEquals(List.of("a", "d"), names(tree));
        assertTrue(tree.click(50, 10, false));
        assertEquals("a", folders.selected.name());
        assertEquals(List.of("a", "b", "d"), names(tree));
        assertTrue(tree.click(50, 10, false));
        assertEquals(List.of("a", "d"), names(tree), "The second click closes it");

        folders.text = "c";
        page.updates.forEach(Runnable::run);
        assertEquals(List.of("a", "b", "c"), names(tree));
        assertTrue(tree.click(50, 10, false));
        folders.text = "";
        page.updates.forEach(Runnable::run);
        assertEquals(List.of("a", "d"), names(tree), "While searching, nothing is opened");

        tree.reveal(new Folder("c", List.of()));
        assertEquals(List.of("a", "b", "c", "d"), names(tree));
        tree.getEntryArea(new Folder("c", List.of()));
        assertEquals(30, tree.getScroll().getTarget(), "It does not scroll to it");

        // Something that is not there yet.
        tree.reveal(new Folder("f", List.of()));
        folders.folders = List.of(new Folder("e", List.of(new Folder("f", List.of()))));
        page.updates.forEach(Runnable::run);
        assertEquals(List.of("e", "f"), names(tree));
    }

    @Test void findsMistakesInTrees() {
        fails("<TreeView Items=\"{Binding chests}\"/>", "It needs a <Node>");
        fails("<TreeView Items=\"{Binding chests}\"><Node Title=\"{Binding name}\"/></TreeView>", "Children");
        fails("<TreeView Items=\"{Binding chests}\"><Node Title=\"{Binding nme}\" Children=\"{Binding name}\"/></TreeView>", "Chest has no public part \"nme\"");
    }

    @Test void findsMistakesInGroups() {
        fails("<EntryView Items=\"{Binding chests}\"><Entry Title=\"{Binding name}\" Group=\"{Binding amount}\"/></EntryView>", "Groups need both");
        fails("<EntryView Items=\"{Binding chests}\"><Entry Title=\"{Binding name}\"/><GroupHeader/></EntryView>", "Groups need both");
        fails("<EntryView Items=\"{Binding chests}\"><Entry Title=\"{Binding name}\" Group=\"{Binding amount}\"/><GroupHeader><TextLine Text=\"{Binding nme}\"/></GroupHeader></EntryView>", "Chest has no public part \"nme\"");
    }

    @Test void findsMistakesInEntries() {
        fails("<EntryView Items=\"{Binding chests}\"><Entry/></EntryView>", "It needs a Title, or widgets inside");
        fails("<EntryView Items=\"{Binding chests}\"><Entry Title=\"{Binding name}\"><Spacer Size=\"1\"/></Entry></EntryView>", "Title cannot be used together with widgets");
        fails("<EntryView Items=\"{Binding chests}\"><Entry><TextLine Text=\"{Binding nme}\"/></Entry></EntryView>", "Chest has no public part \"nme\"");
        fails("<EntryView Items=\"{Binding chests}\" Query=\"{Binding text}\"><Entry><Spacer Size=\"1\"/></Entry></EntryView>", "Query belongs to the text");
        fails("<EntryView Items=\"{Binding chests}\" Columns=\"2\"><Entry Title=\"{Binding name}\"/></EntryView>", "Several columns need widgets");
    }

    private static final String CELL = "<t:probe Text=\"{Binding name}\"/></GridColumn>";

    @Test void tablesSortAndSelect() {
        model.chests.add(new Chest("anvil", 3));
        var page = builder();
        files.put("bookbinder/page.xml", "<Page xmlns=\"bookbinder\" xmlns:t=\"test\"><DataGrid Items=\"{Binding chests}\" Selected=\"{Binding selected}\" RowHeight=\"19\">"
            + "<GridColumn Sort=\"{Binding name}\" Sorted=\"Ascending\">" + CELL + "<GridColumn Sort=\"{Binding amount}\" Width=\"30\"><Spacer Size=\"1\"/></GridColumn></DataGrid></Page>");
        BookWidget grid = page.page(PAGE, Value.of(Model.class, () -> model)).content();
        grid.setArea(new Area(0, 0, 100, 90));
        page.updates.forEach(Runnable::run);
        assertEquals(6, grid.getChildren().size());
        assertTrue(grid.click(20, 5, false));
        assertEquals("anvil", model.selected.name());
        assertTrue(grid.click(20, 25, false));
        assertEquals("Barrel", model.selected.name());

        @SuppressWarnings("unchecked") var table = (DataGrid<Object>) grid;
        table.setOrder(new SortOrder(1, true));
        assertEquals("Barrel", ((Chest) table.getSelected()).name(), "Sorting keeps the selection");
        grid.click(20, 5, false);
        assertEquals("Chest", model.selected.name());

        model.chests.add(new Chest("Crate", 100));
        page.updates.forEach(Runnable::run);
        grid.click(20, 5, false);
        assertEquals("Crate", model.selected.name(), "New entries are sorted too");
    }

    @Test void tablesBuildOnlyVisibleRows() {
        for (int i = 0; i < 1000; i++) model.chests.add(new Chest("Chest " + i, i));
        var page = builder();
        files.put("bookbinder/page.xml", "<Page xmlns=\"bookbinder\" xmlns:t=\"test\"><DataGrid Items=\"{Binding chests}\" RowHeight=\"19\" Frame=\"True\"><GridColumn>" + CELL + "</DataGrid></Page>");
        BookWidget grid = page.page(PAGE, Value.of(Model.class, () -> model)).content();
        grid.setArea(new Area(0, 0, 100, 61));
        page.updates.forEach(Runnable::run);
        assertTrue(PROBES.size() <= 4, "Built: " + PROBES.size());
        assertEquals(1002 * 20 - 1 - 59, grid.getScroll().getMax());
        assertFalse(grid.click(20, 10, false), "Without Selected and Select it only shows something");
    }

    @Test void findsMistakesInTables() {
        fails("<DataGrid Items=\"{Binding chests}\"/>", "It needs a <GridColumn>");
        fails("<DataGrid Items=\"{Binding chests}\"><GridColumn Title=\"a\"/></DataGrid>", "either a Text or widgets");
        fails("<DataGrid Items=\"{Binding chests}\"><GridColumn Text=\"a\"><Spacer/></GridColumn></DataGrid>", "either a Text or widgets");
        fails("<DataGrid Items=\"{Binding chests}\"><GridColumn Text=\"{Binding nme}\"/></DataGrid>", "Chest has no public part \"nme\"");
        fails("<DataGrid Items=\"{Binding chests}\"><GridColumn Text=\"a\" Sorted=\"Ascending\"/></DataGrid>", "Sorted needs Sort");
        fails("<DataGrid Items=\"{Binding chests}\"><GridColumn Text=\"a\" Sort=\"{Binding name}\" Sorted=\"Ascending\"/><GridColumn Text=\"a\" Sort=\"{Binding name}\" Sorted=\"Descending\"/></DataGrid>", "Only one column");
    }

    @Test void tooltipsHaveSeveralLines() {
        var gray = Component.literal("317").withColor(0xaaaaaa);
        assertEquals(List.of(Component.literal("Dirt"), gray), Expression.lines(List.of("Dirt", gray)));
        assertEquals(List.of(Component.literal("Dirt"), Component.literal("317")), Expression.lines("Dirt\n317"));
        assertEquals(List.of(), Expression.lines(null));
    }

    @Test void sortsAnyValues() {
        assertTrue(SortValues.compare(2, 10L) < 0);
        assertTrue(SortValues.compare("anvil", "Barrel") < 0);
        assertTrue(SortValues.compare(null, "a") < 0);
        assertTrue(SortValues.compare(Align.START, Align.END) < 0);
        assertEquals(0, SortValues.compare(null, null));
    }

    @Test void buildsControlsFromFiles() {
        control("box", "<Parameter Name=\"chest\"/><Parameter Name=\"note\" Default=\"none\"/><Parameter Name=\"off\"/>"
            + "<t:probe Text=\"{Param chest.name}\" Flag=\"{Param !off}\"/><t:probe Text=\"{Param note}\" Number=\"{Param chest.amount}\"/><Slot/>");
        model.selected = new Chest("Barrel", 2);
        build("<t:box chest=\"{Binding selected}\" off=\"{Binding open}\"><t:box chest=\"{Binding selected}\" note=\"inside\"/></t:box>");
        assertEquals(4, PROBES.size());
        assertEquals("Barrel", PROBES.get(0).text("Text").get().getString());
        assertTrue(PROBES.get(0).flag("Flag").getAsBoolean());
        assertEquals("none", PROBES.get(1).text("Text").get().getString());
        assertEquals(2, PROBES.get(1).number("Number").getAsInt());
        assertEquals("inside", PROBES.get(3).text("Text").get().getString());
    }

    @Test void controlsPassParametersOn() {
        control("inner", "<Parameter Name=\"value\"/><t:probe Text=\"{Param value}\"/>");
        control("outer", "<Parameter Name=\"chest\"/><t:inner value=\"{Param chest.name}\"/>");
        model.selected = new Chest("Barrel", 2);
        build("<t:outer chest=\"{Binding selected}\"/>");
        assertEquals("Barrel", PROBES.getFirst().text("Text").get().getString());
    }

    @Test void findsWidgetsByName() {
        files.put("bookbinder/page.xml", "<Page xmlns=\"bookbinder\"><Spacer Name=\"gap\" Size=\"4\"/></Page>");
        var builder = builder();
        builder.page(PAGE, Value.of(Model.class, () -> model));
        assertTrue(builder.named.get("gap") instanceof Spacer);
        assertNull(builder.named.get("other"));
    }

    @Test void explainsMistakes() {
        fails("\n<TextLin Text=\"a\"/>", "page.xml, line 3: Unknown element <TextLin>. Did you mean \"TextLine\"?");
        fails("<TextLine Txt=\"a\"/>", "<TextLine> has no attribute Txt. Did you mean \"Text\"?");
        fails("<TextLine/>", "<TextLine> needs the attribute Text");
        fails("<TextLine Text=\"{Binding amonut}\"/>", "Model has no public part \"amonut\". Did you mean \"amount\"?");
        fails("<TextLine Text=\"{Binding hidden}\"/>", "Model.hidden is not public");
        fails("<TextLine Text=\"{Binding selected.nam}\"/>", "Chest has no public part \"nam\"");
        fails("<TextLine Text=\"{Bindng a}\"/>", "Did you mean \"Binding\"?");
        fails("<TextLine Text=\"{Binding text\"/>", "closing brace");
        fails("<TextLine Text=\"{Binding text, Formt=a}\"/>", "Did you mean \"Format\"?");
        fails("<TextLine Text=\"a\" Width=\"wide\"/>", "is not a length");
        fails("<TextLine Text=\"a\" Style=\"Mutd\"/>", "Did you mean \"Muted\"?");
        fails("<SwitchRow Title=\"a\" Value=\"True\"/>", "needs a binding");
        fails("<SwitchRow Title=\"a\" Value=\"{Binding amount}\"/>", "Value needs true or false, but \"amount\" is Integer");
        fails("<NumberRow Title=\"a\" Min=\"0\" Max=\"5\" Value=\"{Binding fixed}\"/>", "can only be read");
        fails("<NumberRow Title=\"a\" Min=\"0\" Max=\"5\" Value=\"{Binding amount, Format=%s}\"/>", "cannot have a Format");
        fails("<TextButton Text=\"a\" Click=\"{Binding twice, Parameter=text}\"/>", "several methods twice");
        fails("<TextButton Text=\"a\" Click=\"{Binding sav}\"/>", "Did you mean \"save\"?");
        fails("<TextButton Text=\"a\" Click=\"{Binding delete}\"/>", "Parameter=");
        fails("<TextButton Text=\"a\" Click=\"{Binding getClass}\"/>", "no method");
        fails("<TextLine Text=\"a\"><TextLine Text=\"b\"/></TextLine>", "cannot stand inside");
        fails("<Repeat Items=\"{Binding chests}\"><TextLine Text=\"{Binding nme}\"/></Repeat>", "Chest has no public part \"nme\"");
        fails("<ChoiceRow Title=\"a\" Value=\"{Binding align}\"><Choice Value=\"Midle\" Text=\"b\"/></ChoiceRow>", "Align has no Midle");
        fails("<EntryView Items=\"{Binding amount}\"/>", "needs a list");
        fails("<Slot/>", "only exists");
        fails("<TextLine Text=\"{Param a}\"/>", "only exists");
        fails("just text", "use an attribute");
        fails("<Column>", "Not valid XML");
        fails("<t:unknown/>", "There is no file assets/test/bookbinder/unknown.xml");
    }

    @Test void findsImpossibleNumbersWithoutBuilding() {
        fails("<Paragraph Text=\"a\" MaxLines=\"0\"/>", "MaxLines=\"0\" is too small, it needs at least 1");
        fails("<TextArea Text=\"{Binding text}\" Lines=\"0\"/>", "at least 1");
        fails("<TextInput Text=\"{Binding text}\" MaxLength=\"-1\"/>", "at least 1");
        fails("<ItemGrid Items=\"{Binding chests}\" Columns=\"0\"/>", "at least 1");
        fails("<Column Gap=\"-1\"/>", "at least 0");
        fails("<NumberRow Title=\"a\" Value=\"{Binding amount}\" Min=\"5\" Max=\"1\"/>", "Impossible range: 5 to 1");
        fails("<Picture Texture=\"Not a path\" TextureWidth=\"1\" TextureHeight=\"1\"/>", "\"Not a path\" is not the path of a file");
        fails("<ItemIcon Item=\"minecraft:chst\"/>", "There is no item minecraft:chst");
        // The entries are only built later, but the mistake is found right away.
        model.chests.clear();
        fails("<Repeat Items=\"{Binding chests}\"><Paragraph Text=\"a\" MaxLines=\"0\"/></Repeat>", "at least 1");
    }

    @Test void knowsTheTypesOfGenericHolders() {
        probe("Switch=\"{Binding on.value}\"").changeFlag("Switch").accept(false);
        assertEquals(false, model.on.value);
        probe("Change=\"{Binding range.again}\"").changeNumber("Change").accept(7);
        assertEquals(7L, model.range.value);
        build("<Repeat Items=\"{Binding stored.value}\"><t:probe Text=\"{Binding name}\"/></Repeat>");
        PROBES.clear();
        fails("<SwitchRow Title=\"a\" Value=\"{Binding range.value}\"/>", "Value needs true or false, but \"range.value\" is Long");
        fails("<Repeat Items=\"{Binding stored.value}\"><TextLine Text=\"{Binding nme}\"/></Repeat>", "Chest has no public part \"nme\"");
        fails("<Repeat Items=\"{Binding names}\"><TextLine Text=\"{Binding nme}\"/></Repeat>", "Chest has no public part \"nme\"");
        fails("<TextButton Text=\"a\" Click=\"{Binding on.put, Parameter=text}\"/>", "put needs Boolean, but gets String");
        fails("<SwitchRow Title=\"a\" Value=\"{Binding raw.value}\"/>", "does not say which type \"raw.value\" has");
        fails("<SwitchRow Title=\"a\" Value=\"{Binding wild.value}\"/>", "does not say which type \"wild.value\" has");
        assertEquals("a", probe("Text=\"{Binding wild.value}\"").text("Text").get().getString());
    }

    @Test void survivesWrongTypesAtRuntime() {
        var wrong = Value.of(Model.class, () -> "not a model").at("amount", new XmlException.Place("test", 1));
        assertNull(wrong.get());
        wrong.set(5);
        Value.of(Model.class, () -> model).at("amount", new XmlException.Place("test", 1)).set("five");
        assertEquals(7, model.amount);
        assertEquals(BookColor.GRAY, Attribute.colorOf("no color"));
        probe("Click=\"{Binding failing}\"").command("Click").run();
    }

    @Test void explainsMistakesInControls() {
        control("loop", "<t:loop/>");
        fails("<t:loop/>", "contains itself");
        control("one", "<Parameter Name=\"title\" Required=\"True\"/><TextLine Text=\"{Param titel}\"/>");
        fails("<t:one/>", "needs the attribute title");
        fails("<t:one title=\"a\"/>", "one.xml, line 2: The control has no <Parameter Name=\"titel\"/>. Did you mean \"title\"?");
        control("closed", "<Spacer/>");
        fails("<t:closed><Spacer/></t:closed>", "no <Slot/>");
    }

    @Test void readsArraysOfNumbers() {
        assertEquals(List.of(3, 4), probe("Items=\"{Binding numbers}\"").list("Items").get());
    }

    @Test void readsFilesWithAByteOrderMark() {
        assertEquals("Page", Node.parse("page.xml", "\uFEFF<Page xmlns=\"bookbinder\"/>").name());
    }

    @Test void readsNothingOutsideOfTheFile() {
        files.put("bookbinder/page.xml", "<!DOCTYPE Page [<!ENTITY x SYSTEM \"file:///etc/hostname\">]><Page xmlns=\"bookbinder\" Title=\"&x;\"/>");
        assertThrows(XmlException.class, () -> builder().page(PAGE, Value.of(Model.class, () -> model)));
    }

    @Test void aNoteStandsNextToThePage() {
        var page = build("<Spacer Size=\"1\"/><Note Title=\"More\"><t:probe Text=\"{Binding text}\"/></Note>");
        assertInstanceOf(Spacer.class, page.content());
        assertEquals("a", PROBES.getFirst().text("Text").get().getString());
        assertTrue(page.note() != null);
        assertNull(build("<Spacer Size=\"1\"/>").note());
    }

    @Test void notesDescribeEachEntry() {
        assertTrue(build("<Notes Items=\"{Binding chests}\" Selected=\"{Binding selected}\"><Note Title=\"{Binding name}\"><t:probe Number=\"{Binding amount}\" Text=\"{Binding $root.text}\"/></Note></Notes>").note() != null);
        fails("<Notes Items=\"{Binding chests}\" Selected=\"{Binding selected}\"/>", "needs a <Note> inside");
        fails("<Notes Items=\"{Binding chests}\" Selected=\"{Binding selected}\"><Note Title=\"{Binding wrong}\"/></Notes>", "wrong");
        fails("<Notes Items=\"{Binding chests}\"><Note/></Notes>", "needs the attribute Selected");
        fails("<Note/><Note/>", "only one <Note>");
        fails("<Column><Note/></Column>", "Note");
    }
}
