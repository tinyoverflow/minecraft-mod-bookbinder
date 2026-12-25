package me.tinyoverflow.bookbinder.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import org.junit.jupiter.api.Test;

class BookColorTest {
    @Test void ownColorsAreTheSameInEveryDesign() {
        assertEquals(0x3366cc, BookColor.of(0x3366cc).getLight());
        assertEquals(0x3366cc, BookColor.of(0x3366cc).getDark());
    }

    @Test void ownColorsCanHaveADarkShade() {
        assertEquals(0x7fa6ff, BookColor.of(0x3366cc, 0x7fa6ff).getDark());
        assertNotEquals(BookColor.of(0x3366cc), BookColor.of(0x3366cc, 0x7fa6ff));
    }

    @Test void ignoresTransparency() { assertEquals(BookColor.of(0x3366cc), BookColor.of(0xff3366cc)); }
}
