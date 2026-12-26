package me.tinyoverflow.bookbinder.api.xml;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Predicate;
import me.tinyoverflow.bookbinder.api.BookNote;
import me.tinyoverflow.bookbinder.api.widget.BookWidget;
import me.tinyoverflow.bookbinder.api.widget.Column;
import me.tinyoverflow.bookbinder.api.widget.Composite;
import me.tinyoverflow.bookbinder.api.xml.XmlException.Place;
import net.minecraft.resources.Identifier;

/** Checks files and turns them into widgets. */
final class XmlBuilder {
    static final Element PAGE = Element.part("One page of a book.").with(Attribute.text("Title", "The heading. Without it, the widgets fill the whole page."))
        .with("Note", Elements.NOTE).with("Notes", Elements.NOTES).withWidgets().checking(Elements::checkNotes);

    /** The text of a file, null if it does not exist. */
    private final Function<Identifier, String> files;
    /** Whether there is an item with that id. */
    private final Predicate<Identifier> items;
    private final Map<Identifier, Node> controls;
    /** The controls we are in, so that none contains itself. */
    private final Deque<Identifier> open = new ArrayDeque<>();
    final List<Runnable> updates = new ArrayList<>();
    final Map<String, BookWidget> named;

    XmlBuilder(Function<Identifier, String> files, Predicate<Identifier> items) {
        this(files, items, new HashMap<>(), new HashMap<>());
    }

    private XmlBuilder(Function<Identifier, String> files, Predicate<Identifier> items, Map<Identifier, Node> controls, Map<String, BookWidget> named) {
        this.files = files;
        this.items = items;
        this.controls = controls;
        this.named = named;
    }

    /** With its own updates, because entries come and go. Their names are not unique, so nobody can find them. */
    XmlBuilder forEntry() {
        return new XmlBuilder(files, items, controls, new HashMap<>());
    }

    record Page(Attributes title, BookWidget content, BookNote<?> note) {}

    static Identifier fileOf(Identifier id) {
        return id.withPath("bookbinder/" + id.getPath() + ".xml");
    }

    private Node read(Identifier id, String root, Place user) {
        Identifier file = fileOf(id);
        String text = files.apply(file);
        String name = "assets/" + file.getNamespace() + "/" + file.getPath();
        if (text == null) throw new XmlException(user, "There is no file " + name);
        Node node = Node.parse(name, text);
        if (!node.mod().isEmpty()) throw new XmlException(node.place(), "The root needs xmlns=\"" + Node.NAMESPACE + "\"");
        if (!node.name().equals(root)) throw new XmlException(node.place(), "The root has to be <" + root + ">, not " + node.title());
        return node;
    }

    Page page(Identifier id, Value model) {
        Node node = read(id, "Page", new Place(id.toString(), 0));
        Scope scope = Scope.of(model);
        check(node, scope);
        var attributes = new Attributes(node, PAGE, scope, this);
        return new Page(attributes, content(attributes.getWidgets(), true), Elements.note(attributes));
    }

    void check(Identifier id, Value model) {
        Node node = read(id, "Page", new Place(id.toString(), 0));
        check(node, Scope.of(model));
    }

    private void check(Node node, Scope scope) {
        checkElement(node, PAGE, scope);
    }

    private static BookWidget content(List<BookWidget> widgets, boolean page) {
        if (widgets.size() == 1) return widgets.getFirst();
        var column = new Column(4);
        widgets.forEach(column::add);
        return page ? column.setScrolling() : column;
    }

    // Checking. It only looks at types and creates nothing, so it works without the game.

    private void checkWidgets(List<Node> nodes, Scope scope) {
        for (Node node : nodes) checkWidget(node, scope);
    }

    private void checkWidget(Node node, Scope scope) {
        if (isSlot(node)) {
            if (scope.params() == null) throw new XmlException(node.place(), "<Slot> only exists in a file whose root is <Control>");
            inSlot(() -> checkWidgets(scope.slot(), scope.slotScope()));
            return;
        }
        Element element = Elements.find(node);
        if (element == null) {
            if (node.mod().isEmpty()) throw new XmlException(node.place(), "Unknown element " + node.title() + Names.suggest(node.name(), Elements.names()));
            inControl(node, scope, (content, inside, usage) -> {
                checkAttributes(node, usage, scope);
                checkWidgets(content, inside);
                return null;
            });
            return;
        }
        checkElement(node, element, scope);
    }

    private void checkElement(Node node, Element element, Scope scope) {
        checkAttributes(node, element, scope);
        var attributes = new Attributes(node, element, scope, this);
        var seen = new ArrayList<String>();
        try {
            element.check.accept(attributes);
        } catch (IllegalArgumentException e) {
            throw new XmlException(node.place(), node.title() + ": " + e.getMessage());
        }
        for (Node child : node.children()) {
            Element.Part part = child.mod().isEmpty() ? element.parts.get(child.name()) : null;
            if (part != null) {
                if (!part.several() && seen.contains(child.name())) throw new XmlException(child.place(), node.title() + " needs only one " + child.title() + ", it is used for every entry");
                seen.add(child.name());
                checkElement(child, part.element(), part.list() == null ? scope : scope.withModel(Value.of(attributes.entryType(part.list()), () -> null)));
                continue;
            }
            switch (element.children) {
                case WIDGETS -> checkWidget(child, scope);
                case PER_ENTRY -> checkWidget(child, scope.withModel(Value.of(attributes.entryType("Items"), () -> null)));
                case NONE -> throw new XmlException(child.place(), child.title() + " cannot stand inside of " + node.title() + (element.parts.isEmpty() ? "" : Names.suggest(child.name(), element.parts.keySet())));
            }
        }
    }

    private void checkAttributes(Node node, Element element, Scope scope) {
        for (String name : node.attributes().keySet()) {
            if (!element.attributes.containsKey(name)) throw new XmlException(node.place(), node.title() + " has no attribute " + name + Names.suggest(name, element.attributes.keySet()));
        }
        var attributes = new Attributes(node, element, scope, this);
        for (Attribute attribute : element.attributes.values()) {
            Expression expression = attributes.find(attribute.name);
            if (expression != null) {
                if (!node.attributes().containsKey(attribute.name)) continue;
                attribute.check(expression, attributes.passed(attribute), node.place());
                if (attribute.kind == Attribute.Kind.ITEM && expression.kind == Expression.Kind.CONSTANT && !items.test(Identifier.tryParse(expression.text.strip()))) throw new XmlException(node.place(), "There is no item " + expression.text);
            } else if (attribute.required) throw new XmlException(node.place(), node.title() + " needs the attribute " + attribute.name);
        }
    }

    // Building, only after checking.

    List<BookWidget> widgets(List<Node> nodes, Scope scope) {
        var all = new ArrayList<BookWidget>();
        for (Node node : nodes) {
            if (isSlot(node)) inSlot(() -> all.addAll(widgets(scope.slot(), scope.slotScope())));
            else all.add(widget(node, scope));
        }
        return all;
    }

    private BookWidget widget(Node node, Scope scope) {
        Element element = Elements.find(node);
        if (element == null) {
            return inControl(node, scope, (content, inside, usage) -> common(new Control(content(widgets(content, inside), false)), new Attributes(node, usage, scope, this)));
        }
        var attributes = new Attributes(node, element, scope, this);
        try {
            return common(element.factory.apply(attributes), attributes);
        } catch (XmlException e) {
            throw e;
        } catch (RuntimeException e) {
            throw new XmlException(node.place(), node.title() + ": " + e.getMessage(), e);
        }
    }

    private static final class Control extends Composite {
        private Control(BookWidget content) {
            setContent(content);
        }
    }

    private BookWidget common(BookWidget widget, Attributes attributes) {
        if (attributes.has("Width")) widget.setWidth(attributes.length("Width"));
        if (attributes.has("Height")) widget.setHeight(attributes.length("Height"));
        if (attributes.has("Visible")) widget.setVisible(attributes.flag("Visible"));
        if (attributes.has("Name")) named.putIfAbsent(attributes.string("Name"), widget);
        return widget;
    }

    // Controls from files

    private static boolean isSlot(Node node) {
        return node.mod().isEmpty() && node.name().equals("Slot");
    }

    /** What stands in a slot belongs to the file outside, so it may use the same control again. */
    private void inSlot(Runnable action) {
        Identifier control = open.poll();
        try {
            action.run();
        } finally {
            if (control != null) open.push(control);
        }
    }

    private static boolean hasSlot(Node node) {
        return isSlot(node) || node.children().stream().anyMatch(XmlBuilder::hasSlot);
    }

    private interface InControl {
        BookWidget use(List<Node> content, Scope inside, Element usage);
    }

    private BookWidget inControl(Node node, Scope scope, InControl action) {
        Identifier id = Identifier.tryBuild(node.mod(), node.name());
        if (id == null) throw new XmlException(node.place(), node.title() + " is not a possible name for a control. The namespace has to be the id of the mod");
        if (open.contains(id)) throw new XmlException(node.place(), node.title() + " contains itself");
        Node control = controls.get(id);
        if (control == null) controls.put(id, control = read(id, "Control", node.place()));
        if (!node.children().isEmpty() && !hasSlot(control)) throw new XmlException(node.place(), "Nothing can stand inside of " + node.title() + ", because its file has no <Slot/>");
        Element usage = Element.widget("", attributes -> null);
        var params = new LinkedHashMap<String, Expression>();
        for (Node child : control.children()) {
            if (!isParameter(child)) continue;
            checkAttributes(child, Elements.PARAMETER, scope);
            Attribute attribute = parameterOf(child);
            if (Element.COMMON.stream().anyMatch(it -> it.name.equals(attribute.name))) throw new XmlException(child.place(), "Every widget already has " + attribute.name + ", choose another name");
            usage.with(attribute);
            String raw = node.attributes().get(attribute.name);
            Expression passed = raw == null ? null : Expression.parse(raw, scope, node.place());
            params.put(attribute.name, passed == null && attribute.fallback != null ? Expression.constant(attribute.fallback, child.place()) : passed);
        }
        // Expressions in the file see the model of the page, like in XAML.
        Scope inside = new Scope(scope.model(), scope.root(), params, node.children(), scope);
        open.push(id);
        try {
            return action.use(control.children().stream().filter(it -> !isParameter(it)).toList(), inside, usage);
        } finally {
            open.pop();
        }
    }

    private static boolean isParameter(Node node) {
        return node.mod().isEmpty() && node.name().equals("Parameter");
    }

    static Attribute parameterOf(Node node) {
        Attribute attribute = Attribute.any(node.attributes().get("Name"), node.attributes().getOrDefault("Description", ""));
        attribute.required = Boolean.parseBoolean(node.attributes().getOrDefault("Required", "False"));
        attribute.fallback = node.attributes().get("Default");
        return attribute;
    }
}
