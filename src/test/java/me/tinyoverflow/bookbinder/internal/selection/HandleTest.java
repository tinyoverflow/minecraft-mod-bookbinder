package me.tinyoverflow.bookbinder.internal.selection;

import static org.junit.jupiter.api.Assertions.assertEquals;

import me.tinyoverflow.bookbinder.api.selection.BlockBox;
import org.junit.jupiter.api.Test;

class HandleTest {
    private static final BlockBox BOX = new BlockBox(0, 0, 0, 4, 4, 4);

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
        assertEquals(new BlockBox(-1, 0, 0, 4, 4, 4), new Handle(-1, 0, 0).step(BOX, 1));
        assertEquals(new BlockBox(0, 1, 0, 4, 4, 4), new Handle(1, -1, 1).step(BOX, 1));
    }
}
