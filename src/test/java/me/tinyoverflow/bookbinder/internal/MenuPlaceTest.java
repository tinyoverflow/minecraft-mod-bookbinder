package me.tinyoverflow.bookbinder.internal;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import me.tinyoverflow.bookbinder.api.Area;
import org.junit.jupiter.api.Test;

class MenuPlaceTest {
    private static final Area SINGLE = new Area(100, 50, 200, 20);
    private static final Area MULTI = new Area(100, 74, 200, 20);

    @Test void nextToTheFirstButton() {
        assertEquals(new Area(304, 50, 20, 20), MenuPlace.find(List.of(MULTI, SINGLE, new Area(100, 98, 98, 20)), 400));
    }

    @Test void leavesOtherButtonsAlone() {
        assertEquals(new Area(304, 74, 20, 20), MenuPlace.find(List.of(SINGLE, new Area(302, 50, 20, 20), MULTI), 400));
    }

    @Test void usesTheLeftSideIfTheRightOneIsFull() {
        assertEquals(new Area(76, 50, 20, 20), MenuPlace.find(List.of(SINGLE, new Area(310, 40, 80, 100), MULTI), 400));
    }

    @Test void usesTheCornerIfThereIsNoRoom() {
        assertEquals(new Area(186, 4, 20, 20), MenuPlace.find(List.of(new Area(5, 50, 200, 20)), 210));
        assertEquals(new Area(376, 4, 20, 20), MenuPlace.find(List.of(), 400));
    }
}
