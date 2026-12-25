package me.tinyoverflow.bookbinder.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class SpringTest {
    private static double after(double seconds, double frame) {
        var spring = new Spring(0);
        spring.setTarget(1);
        for (double left = seconds; left > 0; left -= frame) spring.step(Math.min(left, frame));
        return spring.getValue();
    }

    @Test void overshootsSlightlyAndRests() {
        var spring = new Spring(0);
        spring.setTarget(1);
        double highest = 0;
        for (int i = 0; i < 100; i++) {
            spring.step(.01);
            highest = Math.max(highest, spring.getValue());
        }
        assertTrue(highest > 1.02 && highest < 1.08, "highest " + highest);
        assertTrue(spring.isResting());
        assertEquals(1, spring.getValue());
    }

    @Test void doesNotDependOnTheFrameRate() { assertEquals(after(.1, 1 / 144.0), after(.1, .05), .02); }

    @Test void turnsRoundWithoutAJump() {
        var spring = new Spring(0);
        spring.setTarget(1);
        spring.step(.05);
        double before = spring.getValue();
        spring.setTarget(0);
        assertEquals(before, spring.getValue());
        spring.step(1);
        assertEquals(0, spring.getValue());
    }

    @Test void jumps() {
        var spring = new Spring(0, 30);
        spring.jumpTo(8);
        assertEquals(8, spring.getValue());
        assertEquals(8, spring.getTarget());
        assertTrue(spring.isResting());
    }
}
