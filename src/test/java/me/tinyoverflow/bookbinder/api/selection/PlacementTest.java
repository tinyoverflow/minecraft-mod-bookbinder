package me.tinyoverflow.bookbinder.api.selection;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class PlacementTest {
    private static final Placement PLACE = new Placement(new BlockBox(2, 5, 2, 4, 9, 6), new BlockBox(0, 0, 0, 8, 9, 8), 0);

    @Test
    void turnsAroundTheMiddleOfTheBox() {
        assertEquals(new Placement(new BlockBox(1, 5, 3, 5, 9, 5), new BlockBox(-1, 0, 1, 7, 9, 9), 1), PLACE.turned(1));
        assertEquals(new Placement(new BlockBox(2, 5, 2, 4, 9, 6), new BlockBox(-2, 0, 0, 6, 9, 8), 2), PLACE.turned(2));
        assertEquals(PLACE.turned(3), PLACE.turned(-1));
        assertEquals(PLACE, PLACE.turned(4));
    }

    @Test
    void whatWasInTheEastIsInTheSouthThen() {
        var east = new Placement(new BlockBox(0, 0, 0, 8, 0, 8), new BlockBox(0, 0, 0, 20, 0, 8), 0);
        assertEquals(new BlockBox(0, 0, 0, 8, 0, 20), east.turned(1).limit());
    }

    @Test
    void theBoxIsInsideOfTheLimit() {
        assertThrows(IllegalArgumentException.class, () -> PLACE.withBox(new BlockBox(0, 0, 0, 9, 1, 1)));
    }
}
