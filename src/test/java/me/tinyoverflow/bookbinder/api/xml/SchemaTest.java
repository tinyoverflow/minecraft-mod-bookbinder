package me.tinyoverflow.bookbinder.api.xml;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.IOException;
import java.io.StringReader;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.xml.XMLConstants;
import javax.xml.transform.stream.StreamSource;
import javax.xml.validation.SchemaFactory;
import org.junit.jupiter.api.Test;
import org.xml.sax.SAXException;

class SchemaTest {
    private static final Path FILE = Path.of("src/main/resources/assets/bookbinder/schema/bookbinder.xsd");

    /** Run the tests again after a change, the first run writes the file. */
    @Test void fileIsUpToDate() throws IOException {
        String wanted = Schema.write();
        String found = Files.exists(FILE) ? Files.readString(FILE) : "";
        if (!wanted.equals(found)) {
            Files.createDirectories(FILE.getParent());
            Files.writeString(FILE, wanted);
        }
        assertEquals(wanted, found, "The schema was written again, commit it");
    }

    static void validate(String text) throws SAXException, IOException {
        SchemaFactory.newInstance(XMLConstants.W3C_XML_SCHEMA_NS_URI).newSchema(new StreamSource(new StringReader(Schema.write())))
            .newValidator().validate(new StreamSource(new StringReader(text)));
    }

    private static void valid(String content) {
        assertDoesNotThrow(() -> validate("<Page xmlns=\"bookbinder\" xmlns:t=\"test\">" + content + "</Page>"));
    }

    private static void invalid(String content) {
        assertThrows(SAXException.class, () -> validate("<Page xmlns=\"bookbinder\" xmlns:t=\"test\">" + content + "</Page>"));
    }

    @Test void acceptsWhatTheReaderAccepts() {
        valid("<Column Gap=\"4\" Scroll=\"True\" Height=\"*\"><Row Width=\"2/3\"><TextLine Text=\"a\" Style=\"Muted\"/><t:own thing=\"a\"/></Row></Column>");
        valid("<SwitchRow Title=\"{Text a.b}\" Value=\"{Binding open}\"/><Bar Value=\"{Binding a}\" Color=\"#ff00ff\"/><Bar Value=\"0.5\" Color=\"Gold\"/>");
        valid("<EntryView Items=\"{Binding chests}\"><Entry Title=\"{Binding name}\"/></EntryView>");
        valid("<DataGrid Items=\"{Binding chests}\" RowLines=\"True\"><GridColumn Title=\"a\" Text=\"{Binding name}\" Sorted=\"Descending\"/><GridColumn Width=\"40\"><Spacer/></GridColumn></DataGrid>");
        assertDoesNotThrow(() -> validate("<Control xmlns=\"bookbinder\"><Parameter Name=\"a\"/><TextLine Text=\"{Param a}\" Style=\"{Param b}\"/><Slot/></Control>"));
    }

    @Test void examplesAreValid() throws IOException, SAXException {
        try (var files = Files.list(Path.of("src/example/resources/assets/bookbinder-example/bookbinder"))) {
            for (Path file : files.toList()) validate(Files.readString(file));
        }
    }

    @Test void findsMistakes() {
        invalid("<TextLin Text=\"a\"/>");
        invalid("<TextLine/>");
        invalid("<TextLine Text=\"a\" Style=\"Loud\"/>");
        invalid("<SwitchRow Title=\"a\" Value=\"True\"/>");
        invalid("<Column Gap=\"wide\"/>");
        invalid("<EntryView Items=\"{Binding a}\"><TextLine Text=\"a\"/></EntryView>");
    }
}
