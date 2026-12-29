package me.tinyoverflow.bookbinder.internal.selection;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class RingTurnTest {
    private static final double FRAME = 1 / 60.0;

    private static double degrees(RingTurn ring) { return -Math.toDegrees(ring.getAngle()); }

    /** Whole turns look the same. */
    private static void assertAngle(double expected, double now, double most) { assertEquals(0, Math.IEEEremainder(now - expected, 360), most); }

    private static void rest(RingTurn ring) {
        for (int i = 0; i < 120; i++) ring.advance(FRAME, true);
    }

    @Test
    void itGoesAQuarterFurtherWithEachTurn() {
        var ring = new RingTurn(0);
        for (int i = 1; i <= 8; i++) {
            double before = degrees(ring);
            ring.follow(i % 4);
            assertAngle(before, degrees(ring), 1e-9);
            rest(ring);
            assertAngle(i * 90, degrees(ring), .01);
        }
    }

    @Test
    void itGoesBackTheShortWay() {
        var ring = new RingTurn(0);
        ring.follow(3);
        double before = degrees(ring);
        ring.advance(FRAME, true);
        assertAngle(0, before, 1e-9);
        assertEquals(-8, degrees(ring) - before, 8);
        rest(ring);
        assertAngle(-90, degrees(ring), .01);
    }

    /** Pulled from 0 to 90 degrees, the box turns in the middle of the way. */
    @Test
    void itStaysBelowTheMouse() {
        var ring = new RingTurn(2);
        for (int i = 0; i <= 90; i++) {
            if (i == 46) ring.follow(3);
            ring.hold(Math.toRadians(i < 46 ? i : i - 90));
            ring.advance(FRAME, true);
            assertAngle(180 + i, degrees(ring), 4);
        }
        ring.hold(0);
        rest(ring);
        assertAngle(270, degrees(ring), .01);
    }

    @Test
    void withoutAnimationsItIsThereAtOnce() {
        var ring = new RingTurn(1);
        ring.follow(2);
        ring.advance(FRAME, false);
        assertAngle(180, degrees(ring), 1e-9);
    }
}
