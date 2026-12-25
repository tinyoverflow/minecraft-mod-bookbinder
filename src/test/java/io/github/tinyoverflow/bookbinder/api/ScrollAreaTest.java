package io.github.tinyoverflow.bookbinder.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ScrollAreaTest {
    private final ScrollArea area = new ScrollArea(new Area(0, 10, 100, 50), 90);

    @BeforeEach void setUp() { area.setContent(200); }

    @Test void endsWithTheContent() {
        assertEquals(150, area.getMax());
        area.setOffset(999);
        assertEquals(150, area.getOffset());
    }

    @Test void startsAtTheTop() {
        area.setOffset(-5);
        assertEquals(0, area.getOffset());
    }

    @Test void movesUpWhenTheContentShrinks() {
        area.setOffset(150);
        area.setContent(60);
        assertEquals(10, area.getOffset());
    }

    @Test void doesNotScrollShortContent() {
        area.setContent(40);
        assertFalse(area.canScroll());
        assertFalse(area.grab(91, 20));
    }

    @Test void jumpsToAClickOnTheBar() {
        assertTrue(area.grab(91, 59));
        assertTrue(area.getOffset() > 100);
    }

    @Test void grabsOnlyTheBar() { assertFalse(area.grab(50, 20)); }

    @Test void stopsAfterTheRelease() {
        area.grab(91, 40);
        int offset = area.getOffset();
        area.release();
        assertFalse(area.drag(10));
        assertEquals(offset, area.getOffset());
    }

    @Test void worksInATinyArea() {
        var tiny = new ScrollArea(new Area(0, 0, 80, 5), 90);
        tiny.setContent(50);
        assertTrue(tiny.grab(91, 3));
    }
}
