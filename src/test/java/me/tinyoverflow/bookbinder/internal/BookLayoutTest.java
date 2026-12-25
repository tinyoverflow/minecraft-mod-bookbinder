package me.tinyoverflow.bookbinder.internal;

import static org.junit.jupiter.api.Assertions.assertEquals;

import me.tinyoverflow.bookbinder.api.Area;
import org.junit.jupiter.api.Test;

class BookLayoutTest {
    @Test void tabsAreBelowEachOther() { assertEquals(new Area(-25, 46, 25, 26), BookLayout.tab(1)); }
    @Test void activeIconIsCentered() { assertEquals(new Area(-21, 51, 16, 16), BookLayout.tabIcon(1, true)); }
    @Test void inactiveIconMovesWithTheTab() { assertEquals(new Area(-19, 51, 16, 16), BookLayout.tabIcon(1, false)); }
    @Test void keepsItsSizeWithEnoughSpace() { assertEquals(1f, BookLayout.scale(480, 270)); }
    @Test void shrinksOnSmallWindows() { assertEquals(304f / 422f, BookLayout.scale(320, 240), 0.001f); }
    @Test void startsOnWholePixels() { assertEquals(10.25f, BookLayout.wholePixel(10.3f, 4)); }
    @Test void staysInsideTheBook() { assertEquals(new Area(100, 132, 90, 80), BookLayout.keepInside(new Area(100, 190, 90, 80))); }
}
