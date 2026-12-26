package me.tinyoverflow.bookbinder.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import me.tinyoverflow.bookbinder.api.widget.Spacer;
import me.tinyoverflow.bookbinder.internal.BookClock;
import net.minecraft.util.Util;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class NoteStackTest {
    private long now = 1000;
    private List<String> sheets = new ArrayList<>(List.of("a", "b", "c", "d", "e"));
    private String selected;
    private boolean visible = true;
    private final BookNote<String> note = new BookNote<>(() -> sheets, () -> selected, it -> new Spacer(1)).setVisible(() -> visible);
    private final NoteStack stack = new NoteStack();

    @BeforeEach void setUp() {
        BookClock.millis = () -> now;
        stack.place(140, false, 4);
        stack.update(note, 0);
    }

    @AfterEach void tearDown() {
        BookClock.millis = Util::getMillis;
        BookClock.animated = () -> true;
    }

    private void select(String entry) {
        selected = entry;
        stack.update(note, 0);
    }

    private void pass(int millis) {
        for (int i = 0; i < millis; i += 10) {
            now += 10;
            stack.update(note, 0);
        }
    }

    @Test void onlyTheLastThreeMakeThePileThinner() {
        assertEquals(3, NoteStack.count(5));
        assertEquals(3, NoteStack.count(3));
        assertEquals(2, NoteStack.count(2));
        assertEquals(1, NoteStack.count(1));
    }

    @Test void isThereAtOnceWhenTheBookOpens() {
        assertEquals(1, stack.getSlide());
        assertEquals("a", stack.getShown().entry());
        assertEquals(1, stack.widgets().size());
    }

    @Test void nothingSelectedShowsTheFirstSheet() {
        select("unknown");
        assertEquals("a", stack.getShown().entry());
        assertFalse(stack.isTurning());
    }

    @Test void turnsForwardAndBack() {
        select("c");
        assertTrue(stack.isTurning() && stack.isForward());
        assertTrue(stack.widgets().isEmpty(), "Moving sheets do not react");
        pass(160);
        assertFalse(stack.isTurning());
        select("b");
        assertTrue(stack.isTurning() && !stack.isForward());
    }

    @Test void anotherTargetWhileTurningDoesNotQueueUp() {
        select("b");
        pass(100);
        select("e");
        pass(60);
        assertFalse(stack.isTurning());
        assertEquals("e", stack.getShown().entry());
    }

    @Test void theSameEntryKeepsItsWidgets() {
        var content = stack.getShown().content();
        sheets = new ArrayList<>(List.of("a", "x"));
        stack.update(note, 0);
        assertFalse(stack.isTurning());
        assertSame(content, stack.getShown().content());
        assertEquals(2, stack.getShown().left());
        select("x");
        assertNotSame(content, stack.getShown().content());
    }

    @Test void movesBehindTheBookAndSpringsBack() {
        visible = false;
        pass(60);
        assertTrue(stack.getSlide() > 0 && stack.getSlide() < 1);
        assertFalse(stack.covers(450, 100));
        pass(1000);
        assertEquals(0, stack.getSlide());
        visible = true;
        selected = "d";
        stack.update(note, 0);
        assertFalse(stack.isTurning(), "Nobody sees it turn over");
        double furthest = 0;
        for (int i = 0; i < 100; i++) {
            pass(10);
            furthest = Math.max(furthest, stack.getSlide());
        }
        assertTrue(furthest > 1.02 && furthest < 1.2, "Swings to " + furthest);
        assertEquals(1, stack.getSlide());
    }

    @Test void anEmptyNoteIsNeverShown() {
        sheets = List.of();
        pass(1000);
        assertFalse(stack.isThere());
        assertEquals(0, stack.getSlide());
    }

    @Test void anotherTabIsAlwaysFurther() {
        select("e");
        pass(200);
        stack.update(new BookNote<>(() -> List.of("z"), () -> null, it -> new Spacer(1)), 1);
        assertTrue(stack.isTurning() && stack.isForward());
    }

    @Test void positionsDecideTheDirection() {
        note.setPosition(it -> -sheets.indexOf(it));
        select("c");
        assertTrue(stack.isTurning() && !stack.isForward());
    }

    @Test void theCornerOpensAndCloses() {
        stack.place(0, false, 2);
        assertTrue(stack.widgets().isEmpty());
        assertTrue(stack.onCorner(400, 30));
        assertFalse(stack.covers(100, 100));
        stack.toggle();
        assertTrue(stack.isOpen() && stack.covers(100, 100));
        assertEquals(1, stack.widgets().size());
        select("b");
        assertTrue(stack.isTurning());
        visible = false;
        stack.update(note, 0);
        assertFalse(stack.isOpen() || stack.onCorner(400, 30));
    }

    @Test void moreSpaceMovesItNextToTheBookAgain() {
        stack.place(0, false, 2);
        stack.toggle();
        stack.place(140, false, 4);
        assertFalse(stack.isOpen() || stack.covers(100, 100));
    }

    @Test void withoutAnimationsNothingMoves() {
        BookClock.animated = () -> false;
        select("c");
        assertFalse(stack.isTurning());
        visible = false;
        stack.update(note, 0);
        assertEquals(0, stack.getSlide());
    }

    @Test void canBeAtTheLeft() {
        stack.place(140, true, 4);
        assertTrue(stack.covers(-100, 100));
        assertFalse(stack.covers(450, 100));
        stack.place(0, true, 2);
        assertTrue(stack.onCorner(-5, 30));
        assertFalse(stack.onCorner(400, 30));
    }
}
