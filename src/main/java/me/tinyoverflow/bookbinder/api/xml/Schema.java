package me.tinyoverflow.bookbinder.api.xml;

import java.util.Collection;
import java.util.List;

/** Writes the schema with which an IDE completes and checks the files. */
final class Schema {
    private final StringBuilder out = new StringBuilder();
    private int depth;

    private Schema() {}

    static String write() {
        var schema = new Schema();
        schema.write(Elements.own());
        return schema.out.toString();
    }

    private void line(String text) {
        out.append("  ".repeat(depth)).append(text).append('\n');
    }

    private void open(String text) {
        line("<" + text + ">");
        depth++;
    }

    private void close(String name) {
        depth--;
        line("</" + name + ">");
    }

    private static String escape(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }

    private void doc(String text) {
        if (!text.isEmpty()) line("<xs:annotation><xs:documentation>" + escape(text) + "</xs:documentation></xs:annotation>");
    }

    private void write(java.util.Map<String, Element> elements) {
        line("<?xml version=\"1.0\" encoding=\"UTF-8\"?>");
        line("<!-- Generated from Elements.java by SchemaTest, do not change it by hand. -->");
        open("xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\" xmlns=\"" + Node.NAMESPACE + "\" targetNamespace=\"" + Node.NAMESPACE + "\" elementFormDefault=\"qualified\"");
        simpleTypes();
        open("xs:group name=\"Widgets\"");
        open("xs:choice");
        elements.forEach((name, element) -> {
            open("xs:element name=\"" + name + "\" type=\"" + name + "\"");
            doc(element.doc);
            close("xs:element");
        });
        open("xs:element name=\"Slot\"");
        doc("Only in a Control: here comes what stands inside of the element that uses it.");
        line("<xs:complexType/>");
        close("xs:element");
        line("<xs:any namespace=\"##other\" processContents=\"lax\"/>");
        close("xs:choice");
        close("xs:group");
        elements.forEach((name, element) -> type(" name=\"" + name + "\"", element, false));
        root("Page", XmlBuilder.PAGE);
        root("Control", Element.part("A widget made of others. The name of the file is the name of its element, with the id of the mod as namespace.").with("Parameter", Elements.PARAMETER));
        close("xs:schema");
    }

    private void root(String name, Element element) {
        open("xs:element name=\"" + name + "\"");
        doc(element.doc);
        type("", element, true);
        close("xs:element");
    }

    private void type(String name, Element element, boolean widgets) {
        open("xs:complexType" + name);
        boolean inside = widgets || element.children != Element.Children.NONE;
        if (inside || !element.parts.isEmpty()) {
            open("xs:choice minOccurs=\"0\" maxOccurs=\"unbounded\"");
            element.parts.forEach((title, part) -> {
                open("xs:element name=\"" + title + "\"");
                doc(part.element().doc);
                type("", part.element(), false);
                close("xs:element");
            });
            if (inside) line("<xs:group ref=\"Widgets\"/>");
            close("xs:choice");
        }
        for (Attribute attribute : element.attributes.values()) attribute(attribute);
        close("xs:complexType");
    }

    private void attribute(Attribute attribute) {
        String start = "xs:attribute name=\"" + attribute.name + "\"" + (attribute.required ? " use=\"required\"" : "");
        String doc = attribute.doc + (attribute.fallback == null ? "" : " Default: " + attribute.fallback + ".");
        if (attribute.kind == Attribute.Kind.CHOICE) {
            open(start);
            doc(doc);
            union("", "Param", attribute.choices, null);
            close("xs:attribute");
            return;
        }
        open(start + " type=\"" + typeOf(attribute) + "\"");
        doc(doc);
        close("xs:attribute");
    }

    private static String typeOf(Attribute attribute) {
        if (attribute.writable) return "Binding";
        return switch (attribute.kind) {
            case TEXT, STRING, BLOCK, VALUE, ANY, CHOICE -> "xs:string";
            case NUMBER -> "Number";
            case DECIMAL -> "Decimal";
            case FLAG -> "Flag";
            case LENGTH -> "Length";
            case COLOR -> "Color";
            case RGB -> "Rgb";
            case ITEM, ENTITY -> "Item";
            case COMMAND, LIST, QUERY -> "Binding";
        };
    }

    private void simpleTypes() {
        open("xs:simpleType name=\"Binding\"");
        doc("{Binding name} for a public field, getter or method of the model, or {Param name} in a Control.");
        line("<xs:restriction base=\"xs:string\"><xs:pattern value=\"\\s*\\{(Binding|Param)(\\s.*)?\\}\\s*\"/></xs:restriction>");
        close("xs:simpleType");
        open("xs:simpleType name=\"Param\"");
        line("<xs:restriction base=\"xs:string\"><xs:pattern value=\"\\s*\\{Param\\s.*\\}\\s*\"/></xs:restriction>");
        close("xs:simpleType");
        union(" name=\"Number\"", "Binding", List.of(), "-?\\d{1,9}");
        union(" name=\"Decimal\"", "Binding", List.of(), "-?\\d+(\\.\\d+)?");
        union(" name=\"Flag\"", "Binding", List.of("True", "False"), "true|false");
        union(" name=\"Length\"", "Param", List.of("Auto", "*"), "\\d+|\\d+/\\d+|\\d+\\*");
        union(" name=\"Color\"", "Binding", new java.util.TreeSet<>(Attribute.COLORS.keySet()), "#[0-9a-fA-F]{6}");
        union(" name=\"Rgb\"", "Binding", List.of(), "#[0-9a-fA-F]{6}");
        union(" name=\"Item\"", "Binding", List.of(), "([a-z0-9_.\\-]+:)?[a-z0-9_.\\-/]+");
    }

    /** Listed values are what the IDE offers. */
    private void union(String name, String expression, Collection<String> values, String pattern) {
        open("xs:simpleType" + name);
        open("xs:union memberTypes=\"" + expression + "\"");
        if (!values.isEmpty()) {
            open("xs:simpleType");
            open("xs:restriction base=\"xs:string\"");
            for (String value : values) line("<xs:enumeration value=\"" + value + "\"/>");
            close("xs:restriction");
            close("xs:simpleType");
        }
        if (pattern != null) line("<xs:simpleType><xs:restriction base=\"xs:string\"><xs:pattern value=\"" + escape(pattern) + "\"/></xs:restriction></xs:simpleType>");
        close("xs:union");
        close("xs:simpleType");
    }
}
