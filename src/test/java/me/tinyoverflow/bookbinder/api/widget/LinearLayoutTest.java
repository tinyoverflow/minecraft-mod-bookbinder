package me.tinyoverflow.bookbinder.api.widget;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import me.tinyoverflow.bookbinder.api.widget.LinearLayout.Part;
import org.junit.jupiter.api.Test;

class LinearLayoutTest {
    private static Part part(Length length, int content, int min) {
        return new Part(length, content, min);
    }

    private static void check(int room, int gap, boolean shrinks, List<Part> parts, int... expected) {
        assertArrayEquals(expected, LinearLayout.distribute(parts, room, gap, shrinks));
    }

    @Test void theRestIsWhatAllOthersLeave() {
        check(100, 5, true, List.of(part(Length.fixed(20), 0, 0), part(Length.FILL, 0, 0), part(Length.CONTENT, 30, 30)), 20, 40, 30);
        check(101, 0, true, List.of(part(Length.FILL, 0, 0), part(Length.FILL, 0, 0)), 51, 50);
        check(90, 0, true, List.of(part(Length.fill(2), 0, 0), part(Length.FILL, 0, 0)), 60, 30);
    }

    @Test void sharesLeaveNoGap() {
        var third = part(Length.share(1, 3), 0, 0);
        check(100, 0, true, List.of(third, third, third), 34, 33, 33);
        check(104, 4, true, List.of(part(Length.share(2, 3), 0, 0), third), 67, 33);
        check(100, 0, true, List.of(part(Length.share(1, 4), 0, 0), part(Length.FILL, 0, 0)), 25, 75);
    }

    @Test void tooLittleSpace() {
        // The one with a minimum keeps it, the others share what is left.
        check(50, 0, true, List.of(part(Length.FILL, 0, 40), part(Length.FILL, 0, 0)), 40, 10);
        check(50, 0, true, List.of(part(Length.CONTENT, 60, 10), part(Length.CONTENT, 20, 20)), 30, 20);
        check(50, 0, false, List.of(part(Length.CONTENT, 60, 10), part(Length.FILL, 0, 15)), 60, 15);
        check(0, 4, true, List.of(part(Length.FILL, 0, 0), part(Length.share(1, 2), 0, 0), part(Length.FILL, 0, 0)), 0, 0, 0);
        check(10, 0, true, List.of());
    }

    @Test void readsLengths() {
        assertEquals(Length.CONTENT, Length.parse("Auto"));
        assertEquals(Length.FILL, Length.parse(" * "));
        assertEquals(Length.fill(3), Length.parse("3*"));
        assertEquals(Length.share(2, 3), Length.parse("2/3"));
        assertEquals(Length.fixed(60), Length.parse("60"));
        for (String wrong : List.of("", "a", "-1", "0*", "3/2", "1/0", "50%")) assertThrows(IllegalArgumentException.class, () -> Length.parse(wrong), wrong);
    }
}
