package me.tinyoverflow.bookbinder.internal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class GridLayoutTest {
    @Test void fillsThePage() {
        var grid = GridLayout.of(45, 176, 100, 9);
        assertEquals(new GridLayout(9, 20, 20, -1, 5), grid);
        assertEquals(98, grid.height());
    }

    @Test void keepsNineColumnsNextToAScrollBar() {
        var grid = GridLayout.of(46, 176, 100, 9);
        assertEquals(new GridLayout(9, 19, 19, -1, 6), grid);
        assertTrue(grid.left() + 8 * 19 + 18 < 171, "Covered by the bar");
        assertTrue(grid.height() > 100);
    }

    @Test void fewerColumnsAreCentered() {
        assertEquals(new GridLayout(5, 20, 20, 39, 1), GridLayout.of(5, 176, 100, 5));
    }

    @Test void emptyGridHasNoHeight() { assertEquals(0, GridLayout.of(0, 176, 100, 9).height()); }

    @Test void findsSlotsButNotTheGaps() {
        var grid = GridLayout.of(45, 176, 100, 9);
        assertEquals(0, grid.at(0, 0));
        assertEquals(10, grid.at(20, 20));
        assertEquals(-1, grid.at(18, 5));
        assertEquals(-1, grid.at(-2, 5));
        assertEquals(-1, grid.at(5, 19));
    }

    @Test void slotsNeverOverlapInANarrowSpace() {
        var grid = GridLayout.of(30, 60, 40, 9);
        assertTrue(grid.columns() >= 1 && grid.columnStep() >= 18);
        assertTrue(grid.left() + (grid.columns() - 1) * grid.columnStep() + 18 <= 60);
    }
}
