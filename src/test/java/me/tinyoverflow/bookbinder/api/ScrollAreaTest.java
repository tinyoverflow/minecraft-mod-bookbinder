package me.tinyoverflow.bookbinder.api;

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

    @Test void revealsWithoutMovingMoreThanNecessary() {
        area.reveal(0, 10);
        assertEquals(0, area.getTarget());
        area.reveal(100, 10);
        assertEquals(60, area.getTarget());
        area.reveal(70, 10);
        assertEquals(60, area.getTarget());
        area.reveal(30, 10);
        assertEquals(30, area.getTarget());
        area.reveal(500, 10);
        assertEquals(150, area.getTarget());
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
        assertEquals(0, area.getOffset());
        area.step(1);
        assertTrue(area.getOffset() > 100);
    }

    @Test void grabsOnlyTheBar() { assertFalse(area.grab(50, 20)); }

    @Test void stopsAfterTheRelease() {
        area.grab(91, 40);
        area.step(1);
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

    @Test void glidesQuicklyToItsTarget() {
        area.scrollBy(100);
        assertEquals(0, area.getOffset());
        area.step(.1);
        assertTrue(area.getOffset() > 85 && area.getOffset() < 100, "After 0.1 s: " + area.getOffset());
        area.step(.3);
        assertEquals(100, area.getOffset());
    }

    @Test void turnsOfTheWheelAddUp() {
        area.scrollBy(22);
        area.scrollBy(22);
        area.step(1);
        assertEquals(44, area.getOffset());
        area.scrollBy(-999);
        area.scrollBy(22);
        area.step(1);
        assertEquals(22, area.getOffset());
    }

    @Test void doesNotDependOnTheFrameRate() {
        var other = new ScrollArea(new Area(0, 10, 100, 50), 90);
        other.setContent(200);
        area.scrollBy(100);
        other.scrollBy(100);
        area.step(.06);
        for (int i = 0; i < 6; i++) other.step(.01);
        assertEquals(area.getOffset(), other.getOffset(), 1);
    }

    @Test void theThumbFollowsTheMouseAtOnce() {
        area.grab(91, 11);
        area.drag(30);
        assertTrue(area.getOffset() > 50);
    }

    @Test void fadesOutWhereSomethingFollows() {
        area.step(0);
        assertEquals(0, area.getFadeAbove());
        assertEquals(1, area.getFadeBelow());
        area.scrollBy(999);
        area.step(.075);
        assertEquals(.5, area.getFadeAbove(), 1e-9);
        assertEquals(.5, area.getFadeBelow(), 1e-9);
        area.step(.1);
        assertEquals(1, area.getFadeAbove());
        assertEquals(0, area.getFadeBelow());
        area.setContent(10);
        area.step(1);
        assertEquals(0, area.getFadeAbove());
    }
}
