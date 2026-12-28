package me.tinyoverflow.bookbinder.internal;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;

import org.junit.jupiter.api.Test;

class PixelScalerTest {
    private static final int RED = 0xfffe0000;
    private static final int BLUE = 0xff0000fe;

    @Test
    void wholeMultiplesStaySharp() {
        assertArrayEquals(new int[] {RED, RED, RED, BLUE, BLUE, BLUE}, PixelScaler.scale(new int[] {RED, BLUE}, 2, 1, 6, 1));
        assertArrayEquals(new int[] {RED, BLUE}, PixelScaler.scale(new int[] {RED, RED, RED, BLUE, BLUE, BLUE}, 6, 1, 2, 1));
    }

    @Test
    void onlyThePixelBetweenTwoColorsIsMixed() {
        assertArrayEquals(new int[] {RED, 0xff7f007f, BLUE}, PixelScaler.scale(new int[] {RED, BLUE}, 2, 1, 3, 1));
    }

    @Test
    void transparentPixelsDoNotChangeTheColor() {
        assertArrayEquals(new int[] {0x80fe0000}, PixelScaler.scale(new int[] {RED, 0x0000ff00}, 2, 1, 1, 1));
    }
}
