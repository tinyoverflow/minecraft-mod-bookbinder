package me.tinyoverflow.bookbinder.internal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import me.tinyoverflow.bookbinder.api.Area;
import me.tinyoverflow.bookbinder.api.TabSide;
import org.joml.Matrix3x2f;
import org.junit.jupiter.api.Test;

class BookLayoutTest {
    @Test void tabsAreBelowEachOther() { assertEquals(new Area(-25, 46, 25, 26), BookLayout.tab(TabSide.LEFT, 1)); }
    @Test void activeIconIsCentered() { assertEquals(new Area(-21, 51, 16, 16), icon(TabSide.LEFT, true)); }
    @Test void inactiveIconMovesWithTheTab() { assertEquals(new Area(-19, 51, 16, 16), icon(TabSide.LEFT, false)); }
    @Test void startsOnWholePixels() { assertEquals(10.25f, BookLayout.wholePixel(10.3f, 4)); }
    @Test void staysInsideTheBook() { assertEquals(new Area(100, 132, 90, 80), BookLayout.keepInside(new Area(100, 190, 90, 80))); }

    private static Area icon(TabSide side, boolean active) {
        return BookLayout.tabIcon(side, BookLayout.tab(side, 1), active);
    }

    @Test void tabsAtTheOtherEdges() {
        assertEquals(new Area(396, 46, 25, 26), BookLayout.tab(TabSide.RIGHT, 1));
        assertEquals(new Area(46, -25, 26, 25), BookLayout.tab(TabSide.TOP, 1));
        assertEquals(new Area(46, 220, 26, 25), BookLayout.tab(TabSide.BOTTOM, 1));
        assertEquals(new Area(401, 51, 16, 16), icon(TabSide.RIGHT, true));
        assertEquals(new Area(399, 51, 16, 16), icon(TabSide.RIGHT, false));
        assertEquals(new Area(51, -21, 16, 16), icon(TabSide.TOP, true));
        assertEquals(new Area(51, 223, 16, 16), icon(TabSide.BOTTOM, false));
    }

    /** With the tab for the settings there is one other tab less. */
    @Test void nothingAtTheEdgeOverlaps() {
        for (TabSide side : TabSide.values()) for (boolean settings : new boolean[] {true, false}) {
            int tabs = BookLayout.tabs(side) - (settings ? 1 : 0);
            Area last = BookLayout.tab(side, tabs - 1);
            Area next = BookLayout.nextTabs(side, tabs);
            assertTrue(!overlap(BookLayout.previousTabs(side), BookLayout.tab(side, 0)), side + ": first arrow");
            assertTrue(!overlap(last, next), side + ": second arrow");
            if (settings) assertTrue(!overlap(next, BookLayout.lastTab(side)), side + ": settings");
            else assertTrue(next.x() + next.w() <= 396 || !side.isHorizontal(), side + ": outside");
        }
    }

    private static boolean overlap(Area a, Area b) {
        return a.x() < b.x() + b.w() && b.x() < a.x() + a.w() && a.y() < b.y() + b.h() && b.y() < a.y() + a.h();
    }

    @Test void aHigherBookHasMoreTabs() {
        assertEquals(6, BookLayout.tabs(TabSide.LEFT));
        assertEquals(12, BookLayout.tabs(TabSide.TOP));
        BookLayout.setHeight(320);
        try {
            assertEquals(9, BookLayout.tabs(TabSide.LEFT));
            assertEquals(new Area(-25, 278, 25, 26), BookLayout.lastTab(TabSide.LEFT));
        } finally {
            BookLayout.setHeight(220);
        }
    }

    /** Minecraft would cut off the last row and column there. */
    @Test void aViewBetweenTwoPixelsIsComplete() {
        var area = new Area(10, 20, 30, 40);
        assertEquals(new Area(15, 27, 30, 40), BookLayout.wholePixels(new Matrix3x2f().translate(5, 7), area));
        assertEquals(new Area(15, 27, 31, 41), BookLayout.wholePixels(new Matrix3x2f().translate(5 + 1 / 3F, 7 + 2 / 3F), area));
        assertEquals(new Area(7, 15, 23, 30), BookLayout.wholePixels(new Matrix3x2f().scale(.75F, .75F), area));
    }
}
