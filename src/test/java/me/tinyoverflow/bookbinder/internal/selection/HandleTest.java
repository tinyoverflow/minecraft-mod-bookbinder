package me.tinyoverflow.bookbinder.internal.selection;

import static org.junit.jupiter.api.Assertions.assertEquals;

import me.tinyoverflow.bookbinder.api.selection.BlockBox;
import me.tinyoverflow.bookbinder.api.selection.Placement;
import org.junit.jupiter.api.Test;

class HandleTest {
    private static final BlockBox BOX = new BlockBox(0, 0, 0, 4, 4, 4);
    private static final Placement FREE = new Placement(BOX, new BlockBox(-99, -99, -99, 99, 99, 99), 0);

    @Test
    void eightCornersAndSixSides() {
        assertEquals(14, Handle.ALL.size());
        assertEquals(8, Handle.ALL.stream().filter(Handle::isCorner).count());
    }

    @Test
    void onlyItsOwnPartMoves() {
        assertEquals(new BlockBox(0, 0, 0, 4, 6, 4), new Handle(0, 1, 0).move(BOX, 9, 2, 9));
        assertEquals(new BlockBox(-2, 0, 0, 4, 4, 7), new Handle(-1, 1, 1).move(BOX, -2, 0, 3));
    }

    @Test
    void oneBlockIsLeft() {
        assertEquals(new BlockBox(0, 0, 0, 0, 4, 4), new Handle(1, 0, 0).move(BOX, -20, 0, 0));
        assertEquals(new BlockBox(4, 0, 0, 4, 4, 4), new Handle(-1, 0, 0).move(BOX, 20, 0, 0));
    }

    @Test
    void theWheelMovesSidesOutwardsAndCornersUp() {
        assertEquals(new BlockBox(-1, 0, 0, 4, 4, 4), new Handle(-1, 0, 0).step(FREE, 1).box());
        assertEquals(new BlockBox(0, 1, 0, 4, 4, 4), new Handle(1, -1, 1).step(FREE, 1).box());
    }

    @Test
    void neverLargerThanTheLimit() {
        var place = Placement.of(BOX);
        assertEquals(place, new Handle(1, 1, 1).move(place, 5, 5, 5));
        assertEquals(new BlockBox(2, 0, 0, 4, 4, 4), new Handle(-1, 0, 0).move(place, 2, 0, 0).box());
    }

    @Test
    void theMiddleMovesEverything() {
        var place = Placement.of(BOX).withBox(new BlockBox(1, 1, 1, 2, 2, 2));
        assertEquals(new Placement(new BlockBox(4, 1, 1, 5, 2, 2), new BlockBox(3, 0, 0, 7, 4, 4), 0), Handle.MIDDLE.move(place, 3, 0, 0));
    }
}
