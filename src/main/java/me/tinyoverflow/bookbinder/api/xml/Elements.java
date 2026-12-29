package me.tinyoverflow.bookbinder.api.xml;

import static me.tinyoverflow.bookbinder.api.xml.Attribute.length;
import static me.tinyoverflow.bookbinder.api.xml.Attribute.block;
import static me.tinyoverflow.bookbinder.api.xml.Attribute.choice;
import static me.tinyoverflow.bookbinder.api.xml.Attribute.color;
import static me.tinyoverflow.bookbinder.api.xml.Attribute.command;
import static me.tinyoverflow.bookbinder.api.xml.Attribute.decimal;
import static me.tinyoverflow.bookbinder.api.xml.Attribute.entity;
import static me.tinyoverflow.bookbinder.api.xml.Attribute.flag;
import static me.tinyoverflow.bookbinder.api.xml.Attribute.item;
import static me.tinyoverflow.bookbinder.api.xml.Attribute.list;
import static me.tinyoverflow.bookbinder.api.xml.Attribute.number;
import static me.tinyoverflow.bookbinder.api.xml.Attribute.query;
import static me.tinyoverflow.bookbinder.api.xml.Attribute.rgb;
import static me.tinyoverflow.bookbinder.api.xml.Attribute.string;
import static me.tinyoverflow.bookbinder.api.xml.Attribute.text;
import static me.tinyoverflow.bookbinder.api.xml.Attribute.value;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.function.IntFunction;
import java.util.function.Supplier;
import me.tinyoverflow.bookbinder.api.BookIcon;
import me.tinyoverflow.bookbinder.api.BookNote;
import me.tinyoverflow.bookbinder.api.ButtonStyle;
import me.tinyoverflow.bookbinder.api.SearchQuery;
import me.tinyoverflow.bookbinder.api.SegmentedBar;
import me.tinyoverflow.bookbinder.api.widget.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;

/** Everything that can stand in an XML file. */
public final class Elements {
    private static final Map<String, Element> OWN = new TreeMap<>();
    private static final Map<Identifier, Element> OTHERS = new ConcurrentHashMap<>();

    private static final Attribute MENU = command("Menu", "What a click with the right mouse button opens. Gets a ContextMenu.Opening with the entry, which is selected already, or null next to all entries. Add what the player can do with it.").passes(ContextMenu.Opening.class);

    static final Element PARAMETER = Element.part("Something that is passed on to the control. Use it with {Param name}.").with(
        string("Name", "The name of the attribute.").required(),
        string("Default", "Used if it is missing."),
        flag("Required", "Whether it has to be there."),
        string("Description", "Shown by the IDE."),
        string("Demo", "Only for previews."));

    private static final Attribute NOTE_VISIBLE = flag("Visible", "If not, the note moves behind the book. Depend on the page and not on the mouse.");
    private static final Attribute NOTE_GAP = number("Gap", "Distance between two widgets.").atLeast(0).fallback("6");

    static final Element NOTE = Element.part("A sheet of paper that looks out from behind the book, for explanations. It scrolls if there is too much on it. In small windows it is hidden until the player clicks it.").with(
        text("Title", "The heading."), query("Query", "Highlights in the title what was searched for."), NOTE_VISIBLE, NOTE_GAP).withWidgets();

    static final Element NOTES = Element.part("A pile of notes next to the book, one for each entry of a list. The one of the selected entry is on top.").with(
        list("Items", "The entries. Without any there is no note.").required(), value("Selected", "Whose note is on top. With null it is the first one.").required().passesEntryOf("Items"),
        query("Query", "Highlights in the titles what was searched for."), NOTE_VISIBLE)
        .with("Note", "Items", Element.part("What a note says. {Binding …} means the entry, {Binding $root.…} still the page.").with(text("Title", "The heading."), NOTE_GAP).withWidgets());

    private Elements() {}

    /**
     * Adds a widget of your mod. It is written with the id of the mod as namespace: {@code <my:gauge xmlns:my="my-mod"/>}.
     * Call it when the game starts. For widgets that only consist of others, a file with {@code <Control>} is enough.
     */
    public static void register(Identifier id, Element element) {
        if (id.getNamespace().equals(Node.NAMESPACE)) throw new IllegalArgumentException("Use the id of your mod: " + id);
        if (OTHERS.putIfAbsent(id, element) != null) throw new IllegalArgumentException("There already is an element " + id);
    }

    static Element find(Node node) {
        if (node.mod().isEmpty()) return OWN.get(node.name());
        Identifier id = Identifier.tryBuild(node.mod(), node.name());
        return id == null ? null : OTHERS.get(id);
    }

    static Collection<String> names() {
        return OWN.keySet();
    }

    static Map<String, Element> own() {
        return OWN;
    }

    /** For what the narrator reads, and where another part keeps it up to date. */
    private static Component once(Attributes a, String name) {
        return a.text(name).get();
    }

    private static <E extends Enum<E>> E choose(Attributes a, String name, Class<E> values, E otherwise) {
        E chosen = a.choice(name, values);
        return chosen == null ? otherwise : chosen;
    }

    private static NumberRange range(Attributes a) {
        return new NumberRange(a.number("Min").getAsInt(), a.number("Max").getAsInt(), a.number("Step").getAsInt());
    }

    private static void checkRange(Attributes a) {
        Integer min = a.writtenNumber("Min");
        Integer max = a.writtenNumber("Max");
        if (min != null && max != null) new NumberRange(min, max, 1);
    }

    private static IntFunction<Component> format(Attributes a) {
        String format = a.string("Format");
        return number -> format == null ? Component.literal(String.valueOf(number)) : Expression.format(format, number);
    }

    private static <R extends SettingRow> R titled(R row, Attributes a) {
        row.setTitle(a.text("Title"));
        return row;
    }

    private static final String FORMAT = "How the number is shown: a text with %s in it like \"%s blocks\", or the key of a translation.";

    static {
        layout();
        texts();
        settings();
        inputs();
        pickers();
        buttons();
        lists();
    }

    private static void layout() {
        OWN.put("Column", Element.widget("Widgets below each other.", a -> {
            var column = new Column(a.number("Gap").getAsInt()).setAlign(choose(a, "Align", Align.class, Align.START)).setWidgets(a.getWidgets());
            return a.flag("Scroll").getAsBoolean() ? column.setScrolling() : column;
        }).with(number("Gap", "Distance between two widgets.").atLeast(0).fallback("4"),
            flag("Scroll", "Whether it scrolls if there is too little space. It then takes the space that is left."),
            choice("Align", Align.class, "Where narrower widgets are.")).withWidgets());
        OWN.put("Row", Element.widget("Widgets next to each other.", a -> {
            var row = new Row(a.number("Gap").getAsInt()).setAlign(choose(a, "Align", Align.class, Align.CENTER));
            a.getWidgets().forEach(row::add);
            return row;
        }).with(number("Gap", "Distance between two widgets.").atLeast(0).fallback("4"),
            choice("Align", Align.class, "Where lower widgets are, usually in the middle.")).withWidgets());
        OWN.put("Line", Element.widget("A thin line from left to right, for example below the heading of a section.", a -> new Line()));
        OWN.put("Leader", Element.widget("Dots between a name and a number in a <Row>, as in a table of contents. They take the space that is left.", a -> new Leader()));
        OWN.put("Spacer", Element.widget("Empty space. Without a size it takes what is left.", a -> a.has("Size") ? new Spacer(a.number("Size").getAsInt()) : new Spacer())
            .with(number("Size", "In pixels.").atLeast(0)));
        OWN.put("Repeat", Element.widget("The widgets inside, once for every entry of a list. {Binding …} then means the entry, {Binding $root.…} still the page.", a -> {
            var repeat = new Repeat(a.number("Gap").getAsInt(), a.list("Items"), entry -> a.widgetsFor(entry, "Items"));
            a.onFrame(repeat::update);
            return repeat;
        }).with(list("Items", "The entries.").required(), number("Gap", "Distance between two widgets.").atLeast(0).fallback("4")).withWidgetsPerEntry());
    }

    private static void texts() {
        OWN.put("TextLine", Element.widget("A text in one line. If it is too long, it is shortened.", a -> new TextLine(a.text("Text"))
            .setStyle(choose(a, "Style", TextStyle.class, TextStyle.NORMAL)).setAlign(choose(a, "Align", Align.class, Align.START)).setQuery(queryOf(a)))
            .with(text("Text", "What it says.").required(), choice("Style", TextStyle.class, "What the text is for."), choice("Align", Align.class, "Where the text is if there is more space."), query("Query", "Highlights what was searched for.")));
        OWN.put("Paragraph", Element.widget("A text with as many lines as it needs.", a -> {
            var paragraph = new Paragraph(a.text("Text")).setStyle(choose(a, "Style", TextStyle.class, TextStyle.NORMAL)).setAlign(choose(a, "Align", Align.class, Align.START)).setQuery(queryOf(a));
            return a.has("MaxLines") ? paragraph.setMaxLines(a.number("MaxLines").getAsInt()) : paragraph;
        }).with(text("Text", "What it says.").required(), choice("Style", TextStyle.class, "What the text is for."), choice("Align", Align.class, "Where the lines are."), query("Query", "Highlights what was searched for."), number("MaxLines", "The last line is shortened if there would be more.").atLeast(1)));
        OWN.put("Badge", Element.widget("A small red label with a number or a word.", a -> new Badge(a.text("Text"))).with(text("Text", "What it says.").required()));
        OWN.put("Bar", Element.widget("A bar that moves softly to its value.", a -> new Bar(a.decimal("Value"), a.color("Color")).setShowsLoss(a.flag("ShowsLoss").getAsBoolean()))
            .with(decimal("Value", "From 0 to 1.").required(), color("Color", "One of the palette or #RRGGBB.").fallback("Gold"), flag("ShowsLoss", "Whether a lost part turns white before it goes, for example for health.")));
        OWN.put("SegmentBar", Element.widget("A bar with several colors next to each other. It moves softly.", a -> {
            var segments = a.list("Segments");
            return new SegmentBar(() -> segments.get().stream().map(SegmentedBar.Segment.class::cast).toList());
        }).with(list("Segments", "The colors from left to right, each a SegmentedBar.Segment.").required()));
        OWN.put("ItemIcon", Element.widget("An item without a frame.", a -> new ItemIcon(a.stack("Item"), a.number("Scale").getAsInt())).with(item("Item", "For example minecraft:chest, or a bound Item or ItemStack.").required(), number("Scale", "2 for twice the size.").atLeast(1).fallback("1")));
        Attribute entity = entity("Entity", "The id of a mob, minecraft:player for whoever is playing, the UUID of any player, or bound to one of these, an EntityType, an Entity or a BookEntity.").required();
        Attribute outerLayer = flag("OuterLayer", "Whether players have the second layer of their skin, for example hats and jackets.").fallback("True");
        Attribute motion = choice("Motion", ModelMotion.class, "Follow looks at the mouse, Spin turns by itself, Drag lets the player turn and zoom.");
        OWN.put("EntityFace", Element.widget("The flat face of a mob or a player, for example for lists.", a -> new EntityFace(a.entity("Entity"), a.number("Size").getAsInt()).setOuterLayer(a.flag("OuterLayer")))
            .with(entity, outerLayer, number("Size", "Width and height. Multiples of 8 are the sharpest.").atLeast(8).fallback("16")));
        OWN.put("EntityView", Element.widget("A mob or a player in 3D. It fits into the space, 60 x 80 without Width and Height.", a -> new EntityView(a.entity("Entity"))
            .setCrop(choose(a, "Crop", EntityCrop.class, EntityCrop.BODY)).setMotion(choose(a, "Motion", ModelMotion.class, ModelMotion.STILL)).setOuterLayer(a.flag("OuterLayer")))
            .with(entity, outerLayer, choice("Crop", EntityCrop.class, "The whole body or only the head."), motion));
        OWN.put("BlockView", Element.widget("A block in 3D. It fits into the space, 60 x 60 without Width and Height.", a -> new BlockView(a.block("Block")).setMotion(choose(a, "Motion", ModelMotion.class, ModelMotion.STILL)))
            .with(block("Block", "For example minecraft:furnace or minecraft:furnace[lit=true], or a bound Block or BlockState.").required(), motion));
        OWN.put("ItemView", Element.widget("An item in 3D. It fits into the space, 60 x 60 without Width and Height.", a -> new ItemView(a.stack("Item")).setMotion(choose(a, "Motion", ModelMotion.class, ModelMotion.STILL)))
            .with(item("Item", "For example minecraft:diamond_sword, or a bound Item or ItemStack.").required(), motion));
        OWN.put("Picture", Element.widget("A picture with a thin frame. What is too much is cut off.", a -> new Picture(Identifier.parse(a.string("Texture")), a.number("TextureWidth").getAsInt(), a.number("TextureHeight").getAsInt()))
            .with(string("Texture", "The file, for example my-mod:textures/gui/picture.png.").required(), number("TextureWidth", "Size of the file.").atLeast(1).required(), number("TextureHeight", "Size of the file.").atLeast(1).required())
            .checking(a -> {
                if (Identifier.tryParse(a.string("Texture")) == null) throw new IllegalArgumentException("\"" + a.string("Texture") + "\" is not the path of a file");
            }));
        OWN.put("EmptyHint", Element.widget("Fills an empty page, so it does not look broken.", a -> new EmptyHint(a.text("Title"), a.text("Text")))
            .with(text("Title", "What is missing.").required(), text("Text", "What the player can do.")));
    }

    private static void settings() {
        Attribute title = text("Title", "What the setting is called.").required();
        OWN.put("SwitchRow", Element.widget("On or off.", a -> titled(new SwitchRow(once(a, "Title"), a.flag("Value"), a.changeFlag("Value")), a))
            .with(title, flag("Value", "The setting.").required().writable()));
        OWN.put("ChoiceRow", Element.widget("One of several values, from a list or written down with <Choice>.", Elements::choiceRow)
            .with(title, value("Value", "The setting.").required().writable().passesEntryOf("Items"), list("Items", "The possible values, read once."))
            .with("Entry", "Items", Element.part("What a value from the list is called.").with(text("Text", "What it says.").required()))
            .with("Choice", Element.part("A possible value.").with(string("Value", "Name of the enum value, a number, True, False or a text, whatever the setting is.").required(), text("Text", "What it says.").required()))
            .checking(a -> a.parts("Choice").forEach(it -> constant(a.typeOf("Value"), it.string("Value")))));
        OWN.put("SliderRow", Element.widget("A number that is dragged.", a -> titled(new SliderRow(once(a, "Title"), () -> range(a), format(a), a.number("Value"), a.changeNumber("Value")), a))
            .with(title, number("Value", "The setting.").required().writable(), number("Min", "The lowest number.").required(), number("Max", "The highest number.").required(), number("Step", "Distance between two numbers.").atLeast(1).fallback("1"), string("Format", FORMAT)).checking(Elements::checkRange));
        OWN.put("NumberRow", Element.widget("A number to type, with buttons for one step less or more.", a -> titled(new NumberRow(once(a, "Title"), range(a), format(a), a.number("Value"), a.changeNumber("Value")), a))
            .with(title, number("Value", "The setting.").required().writable(), number("Min", "The lowest number.").required(), number("Max", "The highest number.").required(), number("Step", "Distance between two numbers.").atLeast(1).fallback("1"), string("Format", FORMAT)).checking(Elements::checkRange));
        OWN.put("NumberField", Element.widget("A number to type between two small buttons, without a title.", a -> {
            var field = new NumberField(once(a, "Label"), range(a), a.has("Format") ? format(a) : number -> Component.literal(String.valueOf(number)), a.number("Value"), a.changeNumber("Value")).setEnabled(a.flag("Enabled"));
            return a.has("BigStep") ? field.setBigStep(a.number("BigStep"), a.has("BigStepTooltip") ? a.text("BigStepTooltip") : null) : field;
        }).with(number("Value", "The number.").required().writable(), text("Label", "For the narrator, read once."), number("Min", "The lowest number.").required(), number("Max", "The highest number.").required(), number("Step", "Distance between two numbers.").atLeast(1).fallback("1"),
            number("BigStep", "What the buttons do with the shift key.").atLeast(1), text("BigStepTooltip", "Says what the shift key does."), string("Format", FORMAT), flag("Enabled", "Whether it can be changed.").fallback("True")).checking(Elements::checkRange));
        OWN.put("ColorRow", Element.widget("A color.", a -> titled(new ColorRow(once(a, "Title"), a.rgb("Value"), a.changeRgb("Value")), a))
            .with(title, rgb("Value", "The setting, a number like 0xRRGGBB.").required().writable()));
        OWN.put("ItemRow", Element.widget("An item, chosen from all of them.", a -> titled(new ItemRow(once(a, "Title"), a.item("Value"), a.changeItem("Value")), a))
            .with(title, item("Value", "The setting: an Item, or its id as String or Identifier.").required().writable()));
    }

    private static void pickers() {
        OWN.put("ColorPicker", Element.widget("Chooses a color, directly on the page.", a -> new ColorPicker(once(a, "Label"), a.rgb("Value"), a.changeRgb("Value")))
            .with(rgb("Value", "A number like 0xRRGGBB.").required().writable(), text("Label", "For the narrator, read once.")));
        OWN.put("ItemPicker", Element.widget("Chooses one of all items, directly on the page.", a -> new ItemPicker(a.item("Value"), a.changeItem("Value")))
            .with(item("Value", "An Item, or its id as String or Identifier.").required().writable()));
    }

    private static ChoiceRow<Object> choiceRow(Attributes a) {
        var values = new ArrayList<Object>(a.list("Items").get());
        var names = new java.util.HashMap<Object, Supplier<Component>>();
        var entry = a.perEntry("Entry", e -> e.text("Text"));
        if (entry != null) for (Object it : values) {
            Component name = entry.apply(it);
            names.put(it, () -> name);
        }
        for (Attributes choice : a.parts("Choice")) {
            Object constant = constant(a.typeOf("Value"), choice.string("Value"));
            if (!names.containsKey(constant) && !values.contains(constant)) values.add(constant);
            names.put(constant, choice.text("Text"));
        }
        return titled(new ChoiceRow<>(once(a, "Title"), values, it -> names.containsKey(it) ? names.get(it).get() : Expression.plain(it), a.value("Value"), a.changeValue("Value")), a);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static Object constant(Class<?> type, String text) {
        if (type.isEnum()) {
            for (Object value : type.getEnumConstants()) if (((Enum) value).name().equalsIgnoreCase(text.strip())) return value;
            throw new IllegalArgumentException(type.getSimpleName() + " has no " + text + Names.suggest(text, java.util.Arrays.stream(type.getEnumConstants()).map(it -> ((Enum) it).name()).toList()));
        }
        return switch (type.getSimpleName()) {
            case "Integer" -> Integer.valueOf(text.strip());
            case "Long" -> Long.valueOf(text.strip());
            case "Double" -> Double.valueOf(text.strip());
            case "Float" -> Float.valueOf(text.strip());
            case "Boolean" -> Boolean.valueOf(text.strip());
            default -> text;
        };
    }

    private static void inputs() {
        Attribute hint = text("Hint", "Shown while it is empty.");
        OWN.put("TextInput", Element.widget("One line of text.", a -> {
            var input = new TextInput(once(a, "Hint"), () -> once(a, "Text").getString(), a.changeText("Text")).setHint(a.text("Hint")).setMaxLength(a.number("MaxLength").getAsInt());
            if (a.has("Icon")) input.setIcon(a.choice("Icon", BookIcon.class));
            if (a.has("Enter")) input.setEnter(a.command("Enter"));
            return input;
        }).with(text("Text", "What is in it, a String.").required().writable(), hint, number("MaxLength", "How many letters fit.").atLeast(1).fallback("256"),
            choice("Icon", BookIcon.class, "A symbol at the left."), command("Enter", "Called when the player presses Enter.")));
        OWN.put("TextRow", Element.widget("A setting that is a short text.", a -> titled(new TextRow(once(a, "Title"), () -> once(a, "Value").getString(), a.changeText("Value")).setHint(a.text("Hint")).setMaxLength(a.number("MaxLength").getAsInt()), a))
            .with(text("Title", "What the setting is called.").required(), text("Value", "The setting, a String.").required().writable(), hint, number("MaxLength", "How many letters fit.").atLeast(1).fallback("256")));
        OWN.put("TextArea", Element.widget("Text with several lines. It grows with the text and scrolls after that. With Height=\"*\" it takes what is left.", a -> {
            var area = new TextArea(once(a, "Hint"), () -> once(a, "Text").getString(), a.changeText("Text")).setHint(a.text("Hint")).setLines(a.number("Lines").getAsInt(), Math.max(a.number("Lines").getAsInt(), a.number("MaxLines").getAsInt()));
            return a.has("MaxLength") ? area.setMaxLength(a.number("MaxLength").getAsInt()) : area;
        }).with(text("Text", "What is in it, a String.").required().writable(), hint, number("MaxLength", "How many letters fit. Without it there is no limit.").atLeast(1),
            number("Lines", "How many are visible at least.").atLeast(1).fallback("3"), number("MaxLines", "How many are visible at most before it scrolls.").atLeast(1).fallback("6")));
    }

    private static void buttons() {
        Attribute click = command("Click", "The public method that is called.");
        Attribute onlyClick = command("Click", "The public method that is called.").required();
        Element popover = Element.part("A note that opens below the button, with other widgets on it. It needs no Click then.").with(string("Name", "To find the Popover in the code, for example to close it."),
            choice("Align", Align.class, "Which edge it has in common with the button."), number("Padding", "Distance between the edge of the note and its content.").atLeast(0).fallback("8"), flag("Centered", "Whether it opens in the middle of the book, for questions.")).withWidgets();
        Attribute enabled = flag("Enabled", "Whether it can be clicked.").fallback("True");
        OWN.put("TextButton", Element.widget("A button with a text.", a -> {
            var style = choose(a, "Style", ButtonStyle.class, ButtonStyle.NORMAL);
            return (a.parts("Popover").isEmpty() ? new TextButton(a.text("Text"), style, a.command("Click")) : new TextButton(a.text("Text"), style, popover(a))).setEnabled(a.flag("Enabled")).setIcon(choose(a, "Icon", BookIcon.class, null));
        })
            .with(text("Text", "What it says.").required(), choice("Icon", BookIcon.class, "The symbol in front of the text."), click, choice("Style", ButtonStyle.class, "Primary for the most important one."), enabled).with("Popover", popover).checking(Elements::checkPopover));
        OWN.put("IconButton", Element.widget("A small button with a symbol.", a -> {
            var icon = a.choice("Icon", BookIcon.class);
            var button = (a.parts("Popover").isEmpty() ? new IconButton(icon, a.text("Tooltip"), a.command("Click")) : new IconButton(icon, a.text("Tooltip"), popover(a))).setEnabled(a.flag("Enabled")).setActive(a.flag("Active"));
            return a.flag("Removes").getAsBoolean() ? button.setRemoves() : button;
        })
            .with(choice("Icon", BookIcon.class, "The symbol.").required(), text("Tooltip", "Has to say what the button does.").required(), click, enabled, flag("Active", "Green while this is true.").fallback("False"), flag("Removes", "Red, for something that deletes.").fallback("False")).with("Popover", popover).checking(Elements::checkPopover));
        OWN.put("ConfirmButton", Element.widget("A button for something that cannot be undone. It asks first.", a -> new ConfirmButton(a.text("Text"), a.text("Question"), a.text("Explanation"), a.text("Confirm"), a.command("Click")).setStyle(choose(a, "Style", ButtonStyle.class, ButtonStyle.PRIMARY)).setEnabled(a.flag("Enabled")))
            .with(text("Text", "What it says.").required(), choice("Style", ButtonStyle.class, "Primary without it."), text("Question", "The heading of the note.").required(), text("Explanation", "What will happen."), text("Confirm", "What the button on the note says.").required(), onlyClick, enabled));
        OWN.put("PageTurner", Element.widget("Arrows to turn pages.", a -> {
            var turner = new PageTurner(a.number("Pages"), a.changeNumber("Page"));
            var page = a.number("Page");
            a.onFrame(() -> turner.setPage(page.getAsInt()));
            return turner;
        }).with(number("Pages", "How many there are.").required(), number("Page", "The open one, the first is 0.").required().writable()));
    }

    private static void checkPopover(Attributes a) {
        int popovers = a.parts("Popover").size();
        if (popovers > 1) throw new IllegalArgumentException("Only one <Popover> can open");
        if (popovers == 1 == a.has("Click")) throw new IllegalArgumentException("It needs either Click or a <Popover>");
    }

    private static Popover popover(Attributes button) {
        Attributes a = button.parts("Popover").getFirst();
        var widgets = a.getWidgets();
        var popover = new Popover(widgets.size() == 1 ? widgets.getFirst() : new Column(4).setWidgets(widgets)).setAlign(choose(a, "Align", Align.class, Align.START)).setPadding(a.number("Padding").getAsInt());
        if (a.flag("Centered").getAsBoolean()) popover.setCentered();
        a.giveName(popover);
        return popover;
    }

    private static void lists() {
        OWN.put("SearchField", Element.widget("Field to search with. It has the focus when the page opens.", Elements::searchField)
            .with(text("Hint", "Shown while it is empty."), query("Text", "What was typed, a String or a SearchQuery.").required().writable(), value("Order", "A SortOrder. Together with <SortField> it adds a symbol for sorting.").writable().passes(SortOrder.class))
            .with("SortField", Element.part("Something to sort by.").with(text("Name", "What it is called, read once.").required(), flag("Descending", "Whether it starts with the largest."))));
        OWN.put("EntryView", Element.widget("Entries that scroll, as a list or with Columns as a grid. <Entry> says how an entry looks, with its attributes or with any widgets inside.", Elements::entryView)
            .with(list("Items", "The entries.").required(), number("Columns", "How many are next to each other. More than 1 needs widgets inside of <Entry>.").atLeast(1).fallback("1"),
                value("Selected", "The selected entry, or null.").writable().passesEntryOf("Items"), command("Select", "Called when the player clicks an entry.").passesEntryOf("Items"), command("DoubleClick", "Called when the player clicks the same entry twice.").passesEntryOf("Items"), MENU,
                flag("Panel", "Whether the entries have a background of their own, if the design has one.").fallback("False"),
                query("Query", "Highlights what was searched for. If <Entry> has widgets, it belongs to their texts instead."),
                number("Gap", "Distance between two entries.").atLeast(0).fallback("0"), number("Padding", "Distance between the edge of an entry and what is in it. Without it, 2 for widgets and otherwise 0.").atLeast(0),
                number("EntryHeight", "Height of an entry. Without it, all are as high as the first one needs.").atLeast(1),
                text("EmptyTitle", "Shown if there are no entries."), text("EmptyText", "What the player can do."))
            .with("Entry", "Items", Element.part("How an entry looks. Either give it a Title and the other attributes, or put any widgets inside, below each other. {Binding …} means the entry, {Binding $root.…} still the page.").with(text("Title", "What it is called."), item("Icon", "An item at the left."), text("Line", "A second line."), text("Number", "At the right edge, for example an amount."), text("Tooltip", "Shown next to the mouse. Can be bound to a list with several lines."),
                value("Group", "What entries of the same group have in common. Needs a <GroupHeader>, and entries that are in the right order already.")).withWidgets())
            .with("GroupHeader", "Items", Element.part("What stands above each group. {Binding …} means the first entry of the group, {Binding $root.…} still the page.").withWidgets())
            .checking(Elements::checkEntry));
        OWN.put("TreeView", Element.widget("Entries that can have others inside, for example folders. A click opens and closes them. <Node> says how an entry looks and what is inside of it.", Elements::treeView)
            .with(list("Items", "The outermost entries.").required(),
                value("Selected", "The selected entry, or null.").writable().passesEntryOf("Items"), command("Select", "Called when the player clicks an entry.").passesEntryOf("Items"), command("DoubleClick", "Called when the player clicks the same entry twice.").passesEntryOf("Items"), MENU,
                command("Moved", "Lets the player drag entries into others. Gets a TreeView.Move with the entry and what it should be in now, null for the outermost ones.").passes(TreeView.Move.class),
                value("Open", "A Set with the entries that are open. The player changes it, so if you keep it, they are open the next time too."),
                query("Query", "Only shows entries with a matching title and what they are in. All of them are open then."),
                flag("Panel", "Whether the entries have a background of their own, if the design has one.").fallback("False"),
                number("RowHeight", "Height of an entry. Without it, there is enough space for the icons.").atLeast(1),
                text("EmptyTitle", "Shown if there are no entries."), text("EmptyText", "What the player can do."))
            .with("Node", "Items", Element.part("How an entry looks. {Binding …} means the entry, {Binding $root.…} still the page.").with(text("Title", "What it is called.").required(),
                list("Children", "The entries inside of it, of the same kind.").required(), flag("Branch", "Whether it can be opened even if there is nothing inside, like an empty folder.").fallback("False"),
                choice("Icon", BookIcon.class, "A symbol at the left."), choice("BranchIcon", BookIcon.class, "The symbol of entries that can be opened. Without it, they have the same."), item("Item", "An item instead of the symbol."),
                text("Number", "At the right edge, for example how much is inside."), text("Tooltip", "Shown next to the mouse. Can be bound to a list with several lines.")))
            .checking(a -> {
                if (a.parts("Node").isEmpty()) throw new IllegalArgumentException("It needs a <Node>");
            }));
        OWN.put("DataGrid", Element.widget("A table with a <GridColumn> for each column. The titles stay at the top while the rows scroll.", Elements::dataGrid)
            .with(list("Items", "The entries, one in each row.").required(),
                value("Selected", "The selected entry, or null. Without it and Select, rows cannot be selected.").writable().passesEntryOf("Items"), command("Select", "Called when the player clicks a row.").passesEntryOf("Items"), command("DoubleClick", "Called when the player clicks the same row twice.").passesEntryOf("Items"), MENU,
                flag("Frame", "Whether there is a line around the table.").fallback("False"), flag("HeaderLine", "Whether there is a line below the titles.").fallback("True"),
                flag("RowLines", "Whether there are lines between the rows.").fallback("False"), flag("ColumnLines", "Whether there are lines between the columns.").fallback("False"),
                color("LineColor", "Without it, lines look like all others in the book."),
                number("RowHeight", "Height of a row. Without it, all are as high as the first one needs.").atLeast(1),
                text("EmptyTitle", "Shown if there are no entries."), text("EmptyText", "What the player can do."))
            .withEach("GridColumn", "Items", Element.part("A column. Either give it a Text, or put any widgets inside. {Binding …} means the entry, {Binding $root.…} still the page.")
                .with(text("Title", "Above the column, the same for all entries. If no column has one, there is no header."), text("Text", "What is in the cells."),
                    query("Query", "Highlights what was searched for in Text."),
                    length("Width", "Auto: as much as the title and the first rows need. 60: pixels. 2/3: a share. *: what is left.").fallback("*"),
                    choice("Align", Align.class, "Where the title and the cells are, End for numbers."),
                    value("Sort", "Lets the player sort by this value, usually the one that is shown."),
                    choice("Sorted", SortDirection.class, "Sorts by this column from the beginning."),
                    flag("DescendingFirst", "Whether the first click on the title shows the largest at the top.").fallback("False")).withWidgets().checking(Elements::checkGridColumn))
            .checking(Elements::checkDataGrid));
        OWN.put("ItemGrid", Element.widget("Items in slots. <ItemSlot> says how an entry looks, without it the entries have to be items.", Elements::itemGrid)
            .with(list("Items", "The entries.").required(), command("Select", "Called when the player clicks an item.").passesEntryOf("Items"), number("Columns", "How many are next to each other.").atLeast(1).fallback("9"))
            .with("ItemSlot", "Items", Element.part("How an entry looks.").with(item("Item", "An Item, an ItemStack or an id.").required(), text("Count", "Shown instead of the size of the stack."), flag("Highlighted", "Whether it has a golden frame."), flag("Faded", "Whether it steps back behind the others."), text("Tooltip", "Shown instead of the usual one. Can be bound to a list with several lines."))));
    }

    private static SearchField searchField(Attributes a) {
        SearchField[] self = new SearchField[1];
        var change = a.changeQuery("Text", () -> self[0].getText());
        var field = self[0] = new SearchField(once(a, "Hint"), change);
        field.setHint(a.text("Hint"));
        var fields = a.parts("SortField").stream().map(it -> it.flag("Descending").getAsBoolean() ? SortField.of(once(it, "Name")).withDescendingFirst() : SortField.of(once(it, "Name"))).toList();
        if (a.has("Order") && !fields.isEmpty()) {
            var order = a.value("Order");
            field.setSorting(fields, () -> order.get() instanceof SortOrder now ? now : new SortOrder(0, false), a.changeValue("Order")::accept);
        }
        var text = a.value("Text");
        a.onFrame(() -> {
            Object value = text.get();
            String now = value instanceof SearchQuery query ? query.getText() : value instanceof String written ? written : field.getText();
            if (!now.equals(field.getText())) field.setText(now);
        });
        return field;
    }

    /** Entries are only read again if there are others, and four times a second, because something inside of them can change. */
    private static final class Refresh {
        private static final long EVERY = 250;
        private final Consumer<List<Object>> show;
        private List<Object> shown;
        private long last;

        private Refresh(Consumer<List<Object>> show) {
            this.show = show;
        }

        private void show(List<Object> now) {
            long time = Util.getMillis();
            if (now.equals(shown) && time - last < EVERY) return;
            shown = now;
            last = time;
            show.accept(now);
        }
    }

    private static void checkEntry(Attributes a) {
        var parts = a.parts("Entry");
        boolean groups = !parts.isEmpty() && parts.getFirst().has("Group");
        if (groups == a.parts("GroupHeader").isEmpty()) throw new IllegalArgumentException("Groups need both, a Group in <Entry> and a <GroupHeader>");
        if (!hasOwnWidgets(a)) {
            if (!parts.isEmpty() && !parts.getFirst().has("Title")) throw new IllegalArgumentException("It needs a Title, or widgets inside of <Entry>");
            var columns = a.writtenNumber("Columns");
            if (columns != null && columns > 1) throw new IllegalArgumentException("Several columns need widgets inside of <Entry>");
            return;
        }
        for (String name : List.of("Title", "Icon", "Line", "Number")) {
            if (parts.getFirst().has(name)) throw new IllegalArgumentException(name + " cannot be used together with widgets inside of <Entry>");
        }
        if (a.has("Query")) throw new IllegalArgumentException("Query belongs to the text inside of <Entry>, for example <TextLine Query=\"…\"/>");
    }

    private static boolean hasOwnWidgets(Attributes a) {
        var parts = a.parts("Entry");
        return !parts.isEmpty() && parts.getFirst().hasChildren();
    }

    private static EntryView<Object> entryView(Attributes a) {
        var select = a.action("Select");
        var changeSelected = a.changeValue("Selected");
        Consumer<Object> click = it -> {
            changeSelected.accept(it);
            select.accept(it);
        };
        // Entries are built while drawing, where nobody expects a mistake. The next update reports it.
        RuntimeException[] mistake = new RuntimeException[1];
        var view = hasOwnWidgets(a) ? ofWidgets(a, click, mistake) : ofTitles(a, click);
        if (!a.parts("GroupHeader").isEmpty()) view.setGroups(a.perEntry("Entry", e -> e.value("Group")), entry -> widgetsOf(a, entry, "GroupHeader", mistake));
        view.setDoubleClick(a.action("DoubleClick")).setPanel(a.flag("Panel").getAsBoolean());
        a.onFrame(() -> {
            for (var child : view.getChildren()) if (child instanceof EntryWidgets it) it.part.update();
            if (mistake[0] != null) throw mistake[0];
        });
        view.setGap(a.number("Gap").getAsInt());
        if (a.has("Menu")) view.setMenu(a.action("Menu")::accept);
        if (a.has("Padding")) view.setPadding(a.number("Padding").getAsInt());
        if (a.has("EntryHeight")) view.setEntryHeight(a.number("EntryHeight").getAsInt());
        if (a.has("EmptyTitle")) view.setHint(a.text("EmptyTitle"), a.text("EmptyText"));
        return view;
    }

    private static EntryView<Object> ofTitles(Attributes a, Consumer<Object> click) {
        var look = a.perEntry("Entry", e -> {
            var title = e.text("Title");
            var icon = e.stack("Icon");
            var tooltip = e.lines("Tooltip");
            var line = e.has("Line") ? e.text("Line") : null;
            var number = e.has("Number") ? e.text("Number") : null;
            return () -> {
                var entry = EntryView.Entry.of(title.get()).withIcon(icon.get()).withTooltip(tooltip.get());
                if (line != null) entry = entry.withLine(line.get());
                return number == null ? entry : entry.withNumber(number.get().getString());
            };
        });
        var list = new EntryView<Object>(it -> look == null ? EntryView.Entry.of(Expression.plain(it)) : look.apply(it), click);
        var items = a.list("Items");
        var selected = a.value("Selected");
        var query = queryOf(a);
        boolean hasSelected = a.has("Selected");
        boolean hasQuery = a.has("Query");
        var refresh = new Refresh(list::setEntries);
        a.onFrame(() -> {
            refresh.show(items.get());
            if (hasSelected) list.setSelected(selected.get());
            if (hasQuery) list.setQuery(query.get());
        });
        return list;
    }

    private static TreeView<Object> treeView(Attributes a) {
        var children = a.perEntry("Node", e -> e.list("Children"));
        var look = a.perEntry("Node", e -> {
            var title = e.text("Title");
            var branch = e.flag("Branch");
            var item = e.stack("Item");
            var number = e.has("Number") ? e.text("Number") : null;
            var tooltip = e.lines("Tooltip");
            var icon = choose(e, "Icon", BookIcon.class, null);
            var branchIcon = choose(e, "BranchIcon", BookIcon.class, null);
            return () -> {
                var node = TreeView.Node.of(title.get()).withIcon(icon).withBranchIcon(branchIcon).withIcon(item.get()).withTooltip(tooltip.get());
                if (branch.getAsBoolean()) node = node.asBranch();
                return number == null ? node : node.withNumber(number.get().getString());
            };
        });
        var select = a.action("Select");
        var changeSelected = a.changeValue("Selected");
        var tree = new TreeView<Object>(look, children, it -> {
            changeSelected.accept(it);
            select.accept(it);
        });
        tree.setDoubleClick(a.action("DoubleClick")).setPanel(a.flag("Panel").getAsBoolean());
        if (a.has("Menu")) tree.setMenu(a.action("Menu")::accept);
        if (a.has("Moved")) tree.setMoved(a.action("Moved")::accept);
        if (a.has("RowHeight")) tree.setRowHeight(a.number("RowHeight").getAsInt());
        if (a.has("EmptyTitle")) tree.setHint(a.text("EmptyTitle"), a.text("EmptyText"));
        var items = a.list("Items");
        var selected = a.value("Selected");
        var open = a.value("Open");
        var query = queryOf(a);
        boolean hasSelected = a.has("Selected");
        boolean hasOpen = a.has("Open");
        boolean hasQuery = a.has("Query");
        var refresh = new Refresh(tree::setRoots);
        a.onFrame(() -> {
            if (hasOpen) tree.setOpen(openOf(open.get()));
            if (hasQuery) tree.setQuery(query.get());
            refresh.show(items.get());
            if (hasSelected) tree.setSelected(selected.get());
        });
        return tree;
    }

    @SuppressWarnings("unchecked")
    private static Set<Object> openOf(Object value) {
        if (value instanceof Set<?> set) return (Set<Object>) set;
        throw new IllegalArgumentException("Open needs a Set");
    }

    /** What stands in {@code <Entry>} or {@code <GridColumn>} for one entry. */
    private static final class EntryWidgets extends Composite {
        private final Attributes part;

        private EntryWidgets(Attributes part) {
            this.part = part;
            var widgets = part.hasChildren() ? part.getWidgets() : List.<BookWidget>of(new TextLine(part.text("Text")).setQuery(queryOf(part)));
            var content = widgets.size() == 1 ? widgets.getFirst() : new Column(0).setWidgets(widgets);
            setContent(content);
            // So a cell of a table can align it.
            setWidth(content.getWidth());
            setHeight(content.getHeight());
            part.update();
        }
    }

    private static BookWidget widgetsOf(Attributes a, Object entry, String part, RuntimeException[] mistake) {
        try {
            return new EntryWidgets(a.partFor(entry, part));
        } catch (RuntimeException e) {
            mistake[0] = e;
            return new Spacer(1);
        }
    }

    private static EntryView<Object> ofWidgets(Attributes a, Consumer<Object> click, RuntimeException[] mistake) {
        var view = new EntryView<Object>(a.number("Columns").getAsInt(), entry -> widgetsOf(a, entry, "Entry", mistake), click).setTooltip(a.perEntry("Entry", e -> e.lines("Tooltip")));
        var items = a.list("Items");
        var selected = a.value("Selected");
        boolean hasSelected = a.has("Selected");
        Object[] shown = new Object[1];
        a.onFrame(() -> {
            var now = items.get();
            if (!now.equals(shown[0])) view.setEntries(now);
            shown[0] = now;
            if (hasSelected) view.setSelected(selected.get());
        });
        return view;
    }

    /** Nothing to highlight without the attribute. */
    private static Supplier<SearchQuery> queryOf(Attributes a) {
        var query = a.value("Query");
        String[] last = {""};
        SearchQuery[] parsed = {SearchQuery.EMPTY};
        return () -> switch (query.get()) {
            case SearchQuery it -> it;
            case String text when text.equals(last[0]) -> parsed[0];
            case String text -> parsed[0] = SearchQuery.of(last[0] = text);
            case null, default -> SearchQuery.EMPTY;
        };
    }

    static void checkNotes(Attributes page) {
        if (page.parts("Note").size() + page.parts("Notes").size() > 1) throw new IllegalArgumentException("There is only one <Note> or <Notes> next to the book");
        for (Attributes notes : page.parts("Notes")) if (!notes.hasPart("Note")) throw new IllegalArgumentException("<Notes> needs a <Note> inside that says how each of them looks");
    }

    /** What stands next to the page, or null. */
    static BookNote<?> note(Attributes page) {
        for (Attributes a : page.parts("Note")) {
            var title = a.has("Title") ? a.text("Title") : null;
            var content = notePaper(a);
            var note = new BookNote<>(() -> List.of(content), () -> null, it -> it).setTitle(it -> title == null ? null : title.get()).setQuery(queryOf(a));
            return a.has("Visible") ? note.setVisible(a.flag("Visible")) : note;
        }
        for (Attributes a : page.parts("Notes")) {
            // The one on top, and the one before while it is turned over.
            var shown = new ArrayDeque<Attributes>();
            RuntimeException[] mistake = new RuntimeException[1];
            var selected = a.value("Selected");
            var note = new BookNote<Object>(a.list("Items"), selected, entry -> {
                try {
                    Attributes part = a.partFor(entry, "Note");
                    var content = notePaper(part);
                    part.update();
                    if (shown.size() > 1) shown.removeFirst();
                    shown.add(part);
                    return content;
                } catch (RuntimeException e) {
                    mistake[0] = e;
                    return new Spacer(1);
                }
            }).setTitle(a.perEntry("Note", e -> e.has("Title") ? e.text("Title") : () -> null)).setQuery(queryOf(a));
            a.onFrame(() -> {
                shown.forEach(Attributes::update);
                if (mistake[0] != null) throw mistake[0];
            });
            return a.has("Visible") ? note.setVisible(a.flag("Visible")) : note;
        }
        return null;
    }

    private static BookWidget notePaper(Attributes a) {
        var widgets = a.getWidgets();
        // Something like a list takes all the space and scrolls by itself.
        if (widgets.size() == 1 && widgets.getFirst().getScroll() != null) return widgets.getFirst();
        return new Column(a.number("Gap").getAsInt()).setScrolling().setWidgets(widgets);
    }

    enum SortDirection { ASCENDING, DESCENDING }

    private static void checkDataGrid(Attributes a) {
        var columns = a.parts("GridColumn");
        if (columns.isEmpty()) throw new IllegalArgumentException("It needs a <GridColumn> for each column");
        if (columns.stream().filter(it -> it.has("Sorted")).count() > 1) throw new IllegalArgumentException("Only one column can be Sorted from the beginning");
    }

    private static void checkGridColumn(Attributes a) {
        if (a.has("Text") == a.hasChildren()) throw new IllegalArgumentException("It needs either a Text or widgets inside");
        if (a.has("Query") && !a.has("Text")) throw new IllegalArgumentException("Query belongs to the text inside, for example <TextLine Query=\"…\"/>");
        if (a.has("Sorted") && !a.has("Sort")) throw new IllegalArgumentException("Sorted needs Sort, the value to sort by");
    }

    private static DataGrid<Object> dataGrid(Attributes a) {
        // Cells are built while drawing, where nobody expects a mistake. The next update reports it.
        RuntimeException[] mistake = new RuntimeException[1];
        var parts = a.partsFor(null, "GridColumn");
        var columns = new ArrayList<DataGrid.GridColumn<Object>>();
        SortOrder order = null;
        for (int i = 0; i < parts.size(); i++) {
            int index = i;
            var part = parts.get(i);
            var column = DataGrid.GridColumn.<Object>of(part.text("Title"), entry -> {
                try {
                    return new EntryWidgets(a.partsFor(entry, "GridColumn").get(index));
                } catch (RuntimeException e) {
                    mistake[0] = e;
                    return new Spacer(1);
                }
            }).withWidth(part.length("Width")).withAlign(choose(part, "Align", Align.class, Align.START));
            if (part.has("Sort")) column = column.withSort(SortValues.by(entry -> a.partsFor(entry, "GridColumn").get(index).get("Sort")));
            if (part.flag("DescendingFirst").getAsBoolean()) column = column.withDescendingFirst();
            if (part.has("Sorted")) order = new SortOrder(i, part.choice("Sorted", SortDirection.class) == SortDirection.DESCENDING);
            columns.add(column);
        }
        var select = a.action("Select");
        var changeSelected = a.changeValue("Selected");
        var grid = new DataGrid<Object>(columns, !a.has("Select") && !a.has("Selected") ? null : it -> {
            changeSelected.accept(it);
            select.accept(it);
        }).setFrame(a.flag("Frame")).setHeaderLine(a.flag("HeaderLine")).setRowLines(a.flag("RowLines")).setColumnLines(a.flag("ColumnLines")).setOrder(order).setDoubleClick(a.action("DoubleClick"));
        if (a.has("Menu")) grid.setMenu(a.action("Menu")::accept);
        if (a.has("LineColor")) grid.setLineColor(a.color("LineColor"));
        if (a.has("RowHeight")) grid.setRowHeight(a.number("RowHeight").getAsInt());
        if (a.has("EmptyTitle")) grid.setHint(a.text("EmptyTitle"), a.text("EmptyText"));
        var items = a.list("Items");
        var selected = a.value("Selected");
        boolean hasSelected = a.has("Selected");
        // Sorts again from time to time too, because values can change.
        var refresh = new Refresh(grid::setEntries);
        a.onFrame(() -> {
            refresh.show(items.get());
            if (hasSelected) grid.setSelected(selected.get());
            for (var cell : grid.getChildren()) if (cell instanceof EntryWidgets it) it.part.update();
            if (mistake[0] != null) throw mistake[0];
        });
        return grid;
    }

    private static ItemGrid itemGrid(Attributes a) {
        var look = a.perEntry("ItemSlot", e -> {
            var item = e.stack("Item");
            var highlighted = e.flag("Highlighted");
            var faded = e.flag("Faded");
            var count = e.has("Count") ? e.text("Count") : null;
            var tooltip = e.has("Tooltip") ? e.lines("Tooltip") : null;
            return () -> {
                var slot = ItemGrid.Slot.of(item.get()).withHighlight(highlighted.getAsBoolean()).withFade(faded.getAsBoolean());
                if (count != null) slot = slot.withCount(count.get().getString());
                return tooltip == null ? slot : slot.withTooltip(tooltip.get());
            };
        });
        var select = a.action("Select");
        var shown = new ArrayList<Object>();
        var grid = new ItemGrid(index -> select.accept(shown.get(index)));
        grid.setColumns(a.number("Columns").getAsInt());
        var items = a.list("Items");
        var refresh = new Refresh(now -> {
            shown.clear();
            shown.addAll(now);
            grid.setItems(now.stream().map(it -> look == null ? ItemGrid.Slot.of(Attributes.stackOf(it)) : look.apply(it)).toList());
        });
        a.onFrame(() -> refresh.show(items.get()));
        return grid;
    }
}
