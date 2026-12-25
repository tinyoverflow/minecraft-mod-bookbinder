package me.tinyoverflow.bookbinder.internal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Every character is 6 wide. */
class ToastLayoutTest {
    private static ToastLayout layout(String title, String text, boolean icon, boolean bar) {
        return ToastLayout.of(title, text, icon, bar, it -> it.length() * 6);
    }

    @Test void oneLineEach() {
        var layout = layout("Title", "Text", true, false);
        assertEquals(30, layout.textX());
        assertEquals(18, layout.textY());
        assertEquals(32, layout.height());
    }

    @Test void onlyATitle() {
        assertEquals(8, layout("Title", "", false, false).textX());
        assertEquals(22, layout("Title", "", false, false).height());
        assertEquals(32, layout("Title", "", true, false).height());
    }

    @Test void growsWithTheText() {
        // 122 wide next to the icon, that is 20 characters
        var layout = layout("A title that needs two lines", "And a text that is so long that it needs three lines", true, false);
        assertEquals(2, layout.title().size());
        assertEquals(3, layout.text().size());
        assertEquals(28, layout.textY());
        assertEquals(62, layout.height());
    }

    @Test void hasRoomForABar() {
        var layout = layout("Title", "Text", true, true);
        assertEquals(29, layout.barY());
        assertEquals(42, layout.height());
    }

    @Test void losesNothing() {
        String text = "Fischereihafenlagerhallenverwaltung and some more words that go on and on until nobody reads them any more";
        for (boolean icon : new boolean[] {true, false}) {
            var layout = layout(text, text, icon, false);
            assertEquals(text.replace(" ", ""), String.join("", layout.title()).replace(" ", ""));
            assertEquals(text.replace(" ", ""), String.join("", layout.text()).replace(" ", ""));
            for (String line : layout.text()) assertTrue(line.length() * 6 <= 160 - layout.textX() - 8, line);
        }
    }
}
