package me.tinyoverflow.bookbinder.api.widget;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class NumberRangeTest {
    private final NumberRange range = new NumberRange(16, 128, 8);

    @Test void findsTheClosestNumber() {
        assertEquals(16, range.limit(3));
        assertEquals(128, range.limit(999));
        assertEquals(24, range.limit(21));
        assertEquals(10, new NumberRange(0, 10, 4).limit(11));
        assertEquals(Integer.MIN_VALUE, new NumberRange(Integer.MIN_VALUE, 0, 1).limit(Long.MIN_VALUE));
    }

    @Test void convertsPositions() {
        assertEquals(16, range.at(0));
        assertEquals(128, range.at(1));
        assertEquals(72, range.at(.5));
        assertEquals(128, range.at(9));
        assertEquals(.5, range.share(72));
        assertEquals(1, range.share(500));
        assertEquals(0, new NumberRange(5, 5, 1).share(5));
    }

    @Test void rejectsImpossibleRanges() {
        assertThrows(IllegalArgumentException.class, () -> new NumberRange(0, 1, 0));
        assertThrows(IllegalArgumentException.class, () -> new NumberRange(2, 1, 1));
    }
}
