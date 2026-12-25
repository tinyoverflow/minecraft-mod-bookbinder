package me.tinyoverflow.bookbinder.internal;

import static me.tinyoverflow.bookbinder.internal.ToastPosition.*;
import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** In a window of 640 x 360. */
class ToastPositionTest {
    @Test void restsAtTheEdge() {
        assertEquals(475, TOP_RIGHT.x(1, 640));
        assertEquals(5, BOTTOM_LEFT.x(1, 640));
        assertEquals(240, TOP.x(1, 640));
        assertEquals(5, TOP_RIGHT.y(1, 5, 32, 360, 5));
        assertEquals(323, BOTTOM_RIGHT.y(1, 5, 32, 360, 5));
        assertEquals(266, BOTTOM.y(1, 62, 32, 360, 62));
    }

    @Test void cornersSlideSideways() {
        assertEquals(644, TOP_RIGHT.x(0, 640));
        assertEquals(-164, TOP_LEFT.x(0, 640));
        assertEquals(5, TOP_RIGHT.y(0, 5, 32, 360, 5));
    }

    @Test void theMiddleSlidesVertically() {
        assertEquals(240, BOTTOM.x(0, 640));
        assertEquals(-36, TOP.y(0, 5, 32, 360, 5));
        // Just below the edge at 301, where everything is cut off
        assertEquals(302, BOTTOM.y(0, 62, 32, 360, 62));
    }
}
