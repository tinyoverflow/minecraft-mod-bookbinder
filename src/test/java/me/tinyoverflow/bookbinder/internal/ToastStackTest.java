package me.tinyoverflow.bookbinder.internal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import me.tinyoverflow.bookbinder.internal.ToastStack.Entry;
import me.tinyoverflow.bookbinder.internal.ToastStack.Key;
import me.tinyoverflow.bookbinder.internal.ToastStack.Message;
import org.junit.jupiter.api.Test;

class ToastStackTest {
    private final ToastStack<String> stack = new ToastStack<>();
    private final Set<String> appeared = new LinkedHashSet<>();
    private int room = 1000;

    private void run(double seconds) {
        for (int i = 0; i < Math.round(seconds * 100); i++) {
            stack.step(.01, 5, 5, room);
            stack.visible().forEach(it -> appeared.add(it.content()));
        }
    }

    private static Message<String> message(Key key, boolean stays, int height, double progress, String content) {
        return new Message<>(key == null ? "a" : key.mod(), key, stays, height, progress, content);
    }

    private static Message<String> text(String content) { return message(null, false, 32, -1, content); }
    private static Key key(String id) { return new Key("a", id); }
    private static Message<String> keyed(String id, String content) { return message(key(id), false, 32, -1, content); }
    private static Message<String> staying(String id) { return message(key(id), true, 32, -1, id); }

    private List<String> contents() { return stack.visible().stream().map(Entry::content).toList(); }
    private Entry<String> first() { return stack.visible().getFirst(); }

    @Test void leavesAfterItsDuration() {
        stack.show(text("1"));
        run(1);
        assertEquals(List.of("1"), contents());
        run(3.9);
        assertEquals(1, first().shown());
        run(2.1);
        assertEquals(List.of(), contents());
    }

    @Test void appearsAndLeavesAtOnceWithoutAnimations() {
        BookClock.animated = () -> false;
        try {
            stack.show(message(key("1"), false, 32, .2, "1"));
            stack.step(.01, 5, 5, room);
            assertEquals(1, first().shown());
            stack.show(message(key("1"), false, 50, .8, "2"));
            stack.step(.01, 5, 5, room);
            assertEquals(.8, first().progress());
            assertEquals(50, first().height());
            run(5.1);
            assertEquals(List.of(), contents());
        } finally {
            BookClock.animated = () -> true;
        }
    }

    @Test void countsOnceArrived() {
        stack.show(text("1"));
        double arrived = 0;
        while (stack.visible().isEmpty() || first().shown() <= .98) {
            run(.01);
            arrived += .01;
        }
        assertTrue(arrived > .05, "arrived " + arrived);
        run(4.9);
        assertEquals(1, first().shown());
        run(.2);
        assertTrue(first().shown() < 1);
    }

    @Test void showsThreeAtMost() {
        for (int i = 1; i <= 5; i++) stack.show(text("" + i));
        run(1);
        assertEquals(List.of("1", "2", "3"), contents());
        assertEquals(2, stack.waiting());
        for (int i = 0; i < 1200; i++) {
            run(.01);
            assertTrue(contents().size() <= 3);
        }
        assertEquals(List.of(), contents());
        assertEquals(List.of("1", "2", "3", "4", "5"), new ArrayList<>(appeared));
    }

    @Test void comesOneAfterAnother() {
        stack.show(text("1"));
        stack.show(text("2"));
        run(.1);
        assertEquals(List.of("1"), contents());
        run(.1);
        assertEquals(List.of("1", "2"), contents());
    }

    @Test void stacksWithAGap() {
        for (int i = 1; i <= 3; i++) stack.show(text("" + i));
        run(1.5);
        assertEquals(List.of(5.0, 40.0, 75.0), stack.visible().stream().map(Entry::offset).toList());
    }

    @Test void growsAndMovesTheOthers() {
        stack.show(keyed("x", "1"));
        stack.show(text("2"));
        run(1.5);
        stack.show(message(key("x"), false, 52, -1, "longer"));
        var second = stack.visible().get(1);
        run(.01);
        assertTrue(first().height() < 35, "height " + first().height());
        assertTrue(second.offset() < 43, "offset " + second.offset());
        run(1);
        assertEquals(52, first().height());
        assertEquals(60, second.offset());
    }

    @Test void updateRestartsTheDuration() {
        stack.show(keyed("x", "1"));
        run(4);
        stack.show(keyed("x", "2"));
        run(4);
        assertEquals(List.of("2"), contents());
        assertEquals(1, first().shown());
    }

    @Test void updatesWhileWaiting() {
        for (int i = 1; i <= 3; i++) stack.show(text("" + i));
        stack.show(keyed("x", "4"));
        stack.show(text("5"));
        run(1);
        stack.show(keyed("x", "new"));
        assertEquals(2, stack.waiting());
        run(12);
        assertEquals(List.of("1", "2", "3", "new", "5"), new ArrayList<>(appeared));
    }

    @Test void turnsRoundWhenLeaving() {
        stack.show(keyed("x", "1"));
        run(1);
        stack.close(key("x"));
        run(.05);
        double before = first().shown();
        assertTrue(before < 1 && before > 0, "shown " + before);
        stack.show(keyed("x", "2"));
        assertEquals(before, first().shown());
        run(1);
        assertEquals(1, first().shown());
        assertEquals(List.of("2"), contents());
    }

    @Test void comesBackAsANewOne() {
        stack.show(keyed("x", "1"));
        run(1);
        int number = first().number();
        run(7);
        stack.show(keyed("x", "2"));
        run(1);
        assertEquals(List.of("2"), contents());
        assertTrue(first().number() != number);
    }

    @Test void keysBelongToTheirMod() {
        stack.show(message(new Key("a", "x"), false, 32, -1, "1"));
        stack.show(message(new Key("b", "x"), false, 32, -1, "2"));
        run(1);
        assertEquals(List.of("1", "2"), contents());
    }

    @Test void withoutKeyAlwaysNew() {
        stack.show(text("1"));
        stack.show(text("1"));
        run(1);
        assertEquals(List.of("1", "1"), contents());
    }

    @Test void staysUntilUpdated() {
        stack.show(staying("x"));
        run(60);
        assertEquals(1, first().shown());
        stack.show(keyed("x", "done"));
        run(7);
        assertEquals(List.of(), contents());
    }

    @Test void closes() {
        for (String id : List.of("1", "2", "3", "4")) stack.show(staying(id));
        run(1);
        stack.close(key("4"));
        assertEquals(0, stack.waiting());
        stack.close(key("unknown"));
        stack.close(key("1"));
        run(1);
        assertEquals(List.of("2", "3"), contents());
        assertEquals(5, first().offset());
    }

    @Test void leaveWorldRemovesStaying() {
        for (String id : List.of("1", "2")) stack.show(staying(id));
        stack.show(text("3"));
        stack.show(staying("4"));
        stack.show(text("5"));
        run(1);
        stack.leaveWorld();
        run(1);
        assertEquals(List.of("3", "5"), contents());
        assertEquals(0, stack.waiting());
    }

    @Test void limitsTheQueue() {
        for (int i = 0; i < 20; i++) assertTrue(stack.show(keyed("" + i, "" + i)));
        for (int i = 20; i < 500; i++) assertFalse(stack.show(text("" + i)));
        assertEquals(20, stack.waiting());
        assertTrue(stack.show(keyed("7", "new")));
        assertEquals(20, stack.waiting());
    }

    @Test void waitsForRoom() {
        room = 100;
        for (int i = 1; i <= 3; i++) stack.show(text("" + i));
        run(1);
        assertEquals(List.of("1", "2"), contents());
        assertEquals(1, stack.waiting());
        run(12);
        assertTrue(appeared.contains("3"));
        stack.show(message(null, false, 300, -1, "high"));
        run(1);
        assertEquals(List.of("high"), contents());
    }

    /** One mod must not use up the places of the others. */
    @Test void limitsEveryModOnItsOwn() {
        for (int i = 0; i < 30; i++) stack.show(text("" + i));
        assertTrue(stack.show(message(new Key("b", "x"), false, 32, -1, "other")));
        assertEquals(21, stack.waiting());
    }

    @Test void closesEverythingOfAMod() {
        stack.show(staying("x"));
        stack.show(message(new Key("b", "x"), true, 32, -1, "other"));
        for (int i = 0; i < 3; i++) stack.show(text("" + i));
        run(1);
        stack.closeAll("a");
        run(1);
        assertEquals(List.of("other"), contents());
        assertEquals(0, stack.waiting());
    }

    @Test void aHighToastDoesNotBlockOthersNextToOneThatStays() {
        room = 100;
        stack.show(staying("stays"));
        stack.show(message(null, false, 80, -1, "high"));
        stack.show(text("small"));
        run(1);
        assertEquals(List.of("stays", "small"), contents());
        stack.close(key("stays"));
        run(7);
        assertTrue(contents().contains("high"));
    }

    @Test void progressMovesSoftly() {
        stack.show(message(key("x"), true, 42, .2, "1"));
        run(.01);
        assertEquals(.2, first().progress());
        stack.show(message(key("x"), true, 42, .8, "2"));
        run(.12);
        assertTrue(first().progress() > .3 && first().progress() < .79, "progress " + first().progress());
        run(.2);
        assertEquals(.8, first().progress());
        stack.show(message(key("x"), true, 32, -1, "3"));
        assertEquals(-1, first().progress());
    }

    @Test void restartSlidesInAgain() {
        stack.show(text("1"));
        stack.show(text("2"));
        run(4);
        stack.restart(62);
        assertEquals(List.of(0.0, 0.0), stack.visible().stream().map(Entry::shown).toList());
        assertEquals(List.of(62.0, 97.0), stack.visible().stream().map(Entry::offset).toList());
        run(2.5);
        assertEquals(List.of(), contents());
    }

    /** The waiting updates of a toast must not lose its first progress. */
    @Test void appearsWithTheLatestProgress() {
        for (int i = 1; i <= 3; i++) stack.show(staying("" + i));
        stack.show(message(key("x"), true, 42, .1, "x"));
        stack.show(message(key("x"), true, 42, .9, "x"));
        run(1);
        stack.close(key("1"));
        while (!contents().contains("x")) run(.01);
        assertEquals(.9, stack.visible().getLast().progress());
    }
}
