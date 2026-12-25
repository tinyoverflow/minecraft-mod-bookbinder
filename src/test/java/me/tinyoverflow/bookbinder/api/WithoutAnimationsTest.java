package me.tinyoverflow.bookbinder.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import me.tinyoverflow.bookbinder.api.widget.BookOverlay;
import me.tinyoverflow.bookbinder.internal.BookClock;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** The player turned them off, mods cannot turn them on again. */
class WithoutAnimationsTest {
    @BeforeEach void setUp() { BookClock.animated = () -> false; }
    @AfterEach void tearDown() { BookClock.animated = () -> true; }

    @Test void barsJump() {
        var bar = new ProgressBar();
        bar.setAnimated(true);
        bar.setShowsLoss(true);
        bar.setValue(1);
        bar.setValue(.5);
        assertEquals(.5, bar.getShown());
        assertEquals(.5, bar.getLost());
    }

    @Test void barsStopMovingAtOnce() {
        BookClock.animated = () -> true;
        var bar = new ProgressBar();
        bar.setValue(0);
        bar.setValue(1);
        bar.step(.1);
        BookClock.animated = () -> false;
        bar.step(.01);
        assertEquals(1, bar.getShown());
    }

    @Test void springsJump() {
        var spring = new Spring(0, 30);
        spring.setTarget(1);
        spring.step(.001);
        assertEquals(1, spring.getValue());
        assertTrue(spring.isResting());
    }

    @Test void scrollingJumps() {
        var scroll = new ScrollArea(new Area(0, 0, 100, 50), 90);
        scroll.setContent(200);
        scroll.step(.001);
        scroll.scrollBy(30);
        scroll.step(.001);
        assertEquals(30, scroll.getOffset());
        assertEquals(1, scroll.getFadeAbove());
    }

    @Test void notesOpenAndCloseAtOnce() {
        var note = new BookOverlay() {
            @Override protected void opened() {}
            @Override public void draw(Pen pen, float delta) {}
        };
        note.open();
        assertEquals(1, note.getProgress());
        assertTrue(note.acceptsClick(false));
        assertFalse(note.acceptsClick(true), "The second half of a double click");
        note.close();
        assertFalse(note.isShowing());
    }
}
