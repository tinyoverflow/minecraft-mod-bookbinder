package io.github.tinyoverflow.bookbinder.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class AreaTest {
    private final Area area = new Area(2, 3, 4, 5);

    @Test void containsItsFirstPixel() { assertTrue(area.contains(2, 3)); }
    @Test void endsBeforeTheNextColumn() { assertFalse(area.contains(6, 3)); }
    @Test void endsBeforeTheNextRow() { assertFalse(area.contains(2, 8)); }
    @Test void hasACenter() {
        assertEquals(4.0, area.getCenterX());
        assertEquals(5.5, area.getCenterY());
    }
}
