package me.tinyoverflow.bookbinder.api.xml;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Function;
import me.tinyoverflow.bookbinder.api.widget.BookWidget;

/** Describes how a widget is written in XML. From this come the reader, its error messages and the schema for the IDE. */
public final class Element {
    static final List<Attribute> COMMON = List.of(
        Attribute.string("Name", "To find the widget in the code."),
        Attribute.length("Width", "Auto: as much as it needs. 60: pixels. 2/3: a share. *: what is left."),
        Attribute.length("Height", "Auto: as much as it needs. 60: pixels. 2/3: a share. *: what is left."),
        Attribute.flag("Visible", "An invisible widget takes no space."));

    enum Children { NONE, WIDGETS, PER_ENTRY }

    /** @param list the attribute with the entries, if there is one part for each entry. Otherwise null */
    record Part(Element element, String list, boolean several) {}

    final String doc;
    final Function<Attributes, ? extends BookWidget> factory;
    final Map<String, Attribute> attributes = new LinkedHashMap<>();
    final Map<String, Part> parts = new LinkedHashMap<>();
    Children children = Children.NONE;
    /** Finds mistakes that the types do not show. */
    Consumer<Attributes> check = attributes -> {};

    private Element(String doc, Function<Attributes, ? extends BookWidget> factory) {
        this.doc = doc;
        this.factory = factory;
        if (factory != null) for (Attribute attribute : COMMON) attributes.put(attribute.name, attribute);
    }

    /** @param doc one sentence for the IDE
     *  @param factory creates the widget. It should read bound values while drawing and not only once */
    public static Element widget(String doc, Function<Attributes, ? extends BookWidget> factory) {
        return new Element(doc, factory);
    }

    /** Not a widget, but a part of one, see {@link #with(String, Element)}. */
    public static Element part(String doc) {
        return new Element(doc, null);
    }

    public Element with(Attribute... more) {
        for (Attribute attribute : more) attributes.put(attribute.name, attribute);
        return this;
    }

    /** Any number of parts with this name can stand inside, see {@link Attributes#parts}. */
    public Element with(String name, Element part) {
        parts.put(name, new Part(part, null, true));
        return this;
    }

    /** One part with this name describes every entry of a list, see {@link Attributes#perEntry}. */
    public Element with(String name, String list, Element part) {
        parts.put(name, new Part(part, list, false));
        return this;
    }

    /** Any number of parts, and each describes something of every entry of a list, see {@link Attributes#partsFor}. */
    Element withEach(String name, String list, Element part) {
        parts.put(name, new Part(part, list, true));
        return this;
    }

    /** Other widgets can stand inside, see {@link Attributes#getWidgets}. */
    public Element withWidgets() {
        children = Children.WIDGETS;
        return this;
    }

    Element checking(Consumer<Attributes> check) {
        this.check = check;
        return this;
    }

    Element withWidgetsPerEntry() {
        children = Children.PER_ENTRY;
        return this;
    }
}
