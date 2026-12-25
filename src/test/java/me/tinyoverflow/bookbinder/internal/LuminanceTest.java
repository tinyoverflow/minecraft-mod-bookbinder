package me.tinyoverflow.bookbinder.internal;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class LuminanceTest {
    private static double luminance(int... argb) { return Luminance.averageLuminance(argb); }

    @Test void whiteIsBrightest() { assertEquals(255.0, luminance(0xffffffff), 0.01); }
    @Test void blackIsDarkest() { assertEquals(0.0, luminance(0xff000000), 0.01); }
    @Test void greenWeighsMost() { assertEquals(150.45, luminance(0xff00ff00), 0.01); }
    @Test void ignoresTransparentPixels() { assertEquals(255.0, luminance(0xffffffff, 0), 0.01); }
    @Test void onlyTransparentPixelsAreZero() { assertEquals(0.0, luminance(0x00ffffff, 0), 0.01); }
    @Test void averageColorIsOpaque() { assertEquals(0xff800080, Luminance.averageColor(new int[] {0xffff0000, 0xff0000ff})); }

    @Test void keepsHowSeeThroughAPanelIs() {
        assertEquals(0x80ff0000, Luminance.averageFill(new int[] {0xffff0000, 0x01ff0000}));
        assertEquals(0, Luminance.averageFill(new int[0]));
    }
}
