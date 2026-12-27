package me.tinyoverflow.bookbinder.internal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import me.tinyoverflow.bookbinder.api.TabSide;
import org.junit.jupiter.api.Test;

class BookPlaceTest {
    @Test void withoutANoteOnlyTheTabsMoveTheBook() {
        var place = BookPlace.of(480, 270, 4, false, TabSide.LEFT, 220);
        assertEquals(1, place.scale());
        assertEquals(55, place.x());
        assertEquals(25, place.y());
        assertEquals(0, place.noteWidth());
    }

    @Test void shrinksWithoutANote() { assertEquals(304f / 422f, BookPlace.of(320, 240, 2, false, TabSide.LEFT, 220).scale(), .001f); }

    @Test void keepsItsSizeIfTheNoteFits() {
        var place = BookPlace.of(640, 360, 4, true, TabSide.LEFT, 220);
        assertEquals(1, place.scale());
        assertEquals(140, place.noteWidth());
        // The tabs, the book and the note are in the middle together.
        assertEquals((640 - 26 - 396 - 140) / 2f + 26, place.x());
    }

    @Test void goesDownOneStepInFullHd() {
        var place = BookPlace.of(480, 270, 4, true, TabSide.LEFT, 220);
        assertEquals(.75f, place.scale());
        assertEquals(140, place.noteWidth());
    }

    @Test void neverGoesBelowTheSecondStep() {
        // 427 units at step 2, step 1 would have enough space.
        var place = BookPlace.of(427, 240, 2, true, TabSide.LEFT, 220);
        assertEquals(0, place.noteWidth());
        assertEquals(411f / 436f, place.scale(), .001f);
        assertTrue(place.x() + (396 + BookPlace.CORNER) * place.scale() <= 427 - 7);
    }

    @Test void theFirstStepIsUsedIfThePlayerChoseIt() { assertEquals(140, BookPlace.of(1920, 1080, 1, true, TabSide.LEFT, 220).noteWidth()); }

    @Test void theNoteIsNarrowerIfThatIsEnough() {
        var place = BookPlace.of(566, 300, 3, true, TabSide.LEFT, 220);
        assertEquals(1, place.scale());
        assertEquals(128, place.noteWidth());
    }

    @Test void needsTheHeightToo() { assertEquals(2f / 3, BookPlace.of(700, 230, 3, true, TabSide.LEFT, 220).scale(), .001f); }

    @Test void withTabsAtTheRightTheNoteIsAtTheLeft() {
        var place = BookPlace.of(640, 360, 4, true, TabSide.RIGHT, 220);
        assertTrue(place.noteLeft());
        assertEquals((640 - 26 - 396 - 140) / 2f + 140, place.x());
    }

    @Test void tabsAtTheTopNeedHeight() {
        var place = BookPlace.of(480, 270, 4, false, TabSide.TOP, 220);
        assertEquals(1, place.scale());
        assertEquals(42, place.x());
        assertEquals(12 + 26, place.y());
        assertEquals(12, BookPlace.of(480, 270, 4, false, TabSide.BOTTOM, 220).y());
        assertEquals(224f / 246f, BookPlace.of(480, 240, 2, false, TabSide.BOTTOM, 220).scale(), .001f);
    }

    @Test void withoutTabsTheBookIsInTheMiddle() { assertEquals(42, BookPlace.of(480, 270, 4, false, null, 220).x()); }

    @Test void growsAsFarAsTheWindowAllows() {
        assertEquals(254, BookPlace.of(480, 270, 4, false, TabSide.LEFT, 320).height());
        assertEquals(320, BookPlace.of(640, 360, 4, false, TabSide.LEFT, 320).height());
        assertEquals(228, BookPlace.of(480, 270, 4, false, TabSide.TOP, 320).height());
        // At the smaller step there is more space above and below.
        assertEquals(320, BookPlace.of(480, 270, 4, true, TabSide.LEFT, 320).height());
    }

    @Test void neverGetsLowerThanUsual() { assertEquals(220, BookPlace.of(800, 200, 2, false, TabSide.LEFT, 320).height()); }

    @Test void aGrownBookIsInTheMiddle() { assertEquals(20, BookPlace.of(640, 360, 4, false, null, 320).y()); }
}
