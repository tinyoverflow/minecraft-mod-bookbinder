package me.tinyoverflow.bookbinder.api.xml;

import java.io.StringReader;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.xml.stream.XMLInputFactory;
import javax.xml.stream.XMLStreamConstants;
import javax.xml.stream.XMLStreamException;
import javax.xml.stream.XMLStreamReader;
import me.tinyoverflow.bookbinder.api.xml.XmlException.Place;

/** An element as it stands in the file. {@code mod} is empty for elements of Bookbinder. */
record Node(String mod, String name, Map<String, String> attributes, List<Node> children, Place place) {
    static final String NAMESPACE = "bookbinder";

    static Node parse(String file, String text) {
        var factory = XMLInputFactory.newDefaultFactory();
        // Nothing outside of the file is ever read.
        factory.setProperty(XMLInputFactory.SUPPORT_DTD, false);
        factory.setProperty(XMLInputFactory.IS_SUPPORTING_EXTERNAL_ENTITIES, false);
        var open = new ArrayDeque<Node>();
        Node root = null;
        try {
            XMLStreamReader reader = factory.createXMLStreamReader(new StringReader(text.startsWith("\uFEFF") ? text.substring(1) : text));
            while (reader.hasNext()) {
                var place = new Place(file, reader.getLocation().getLineNumber());
                switch (reader.next()) {
                    case XMLStreamConstants.START_ELEMENT -> {
                        place = new Place(file, reader.getLocation().getLineNumber());
                        Node node = read(reader, place);
                        if (root == null) root = node;
                        else open.peek().children.add(node);
                        open.push(node);
                    }
                    case XMLStreamConstants.END_ELEMENT -> open.pop();
                    case XMLStreamConstants.CHARACTERS, XMLStreamConstants.CDATA -> {
                        if (!reader.isWhiteSpace()) throw new XmlException(place, "Text between the elements does nothing, use an attribute: \"" + reader.getText().strip() + "\"");
                    }
                    case XMLStreamConstants.DTD, XMLStreamConstants.ENTITY_REFERENCE -> throw new XmlException(place, "Document types and entities are not supported");
                    default -> {}
                }
            }
        } catch (XMLStreamException e) {
            int line = e.getLocation() == null ? 0 : e.getLocation().getLineNumber();
            String message = String.valueOf(e.getMessage());
            throw new XmlException(new Place(file, line), "Not valid XML: " + message.substring(message.indexOf("Message: ") < 0 ? 0 : message.indexOf("Message: ") + 9).strip(), e);
        }
        return root;
    }

    private static Node read(XMLStreamReader reader, Place place) {
        String namespace = reader.getNamespaceURI() == null ? "" : reader.getNamespaceURI();
        var attributes = new LinkedHashMap<String, String>();
        for (int i = 0; i < reader.getAttributeCount(); i++) {
            // Others are for the IDE, for example the position of the schema.
            if (reader.getAttributeNamespace(i) == null || reader.getAttributeNamespace(i).isEmpty()) attributes.put(reader.getAttributeLocalName(i), reader.getAttributeValue(i));
        }
        return new Node(namespace.equals(NAMESPACE) ? "" : namespace, reader.getLocalName(), attributes, new ArrayList<>(), place);
    }

    String title() {
        return "<" + (mod.isEmpty() ? "" : mod + ":") + name + ">";
    }
}
