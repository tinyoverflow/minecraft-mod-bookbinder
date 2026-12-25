package me.tinyoverflow.bookbinder.internal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;

class HsvTest {
    @Test void keepsEveryColor() {
        for (int color : List.of(0x000000, 0xffffff, 0xd9883d, 0x3366cc, 0x00ff00, 0xff0001)) assertEquals(color, Hsv.of(color).rgb());
        var random = new Random(1);
        for (int i = 0; i < 1000; i++) {
            int color = random.nextInt(0x1000000);
            assertEquals(color, Hsv.of(color).rgb());
        }
    }

    @Test void readsOnlyCompleteCodes() {
        assertEquals(0x3366cc, Hsv.parse("#3366CC").getAsInt());
        assertEquals(0x3366cc, Hsv.parse(" 3366cc").getAsInt());
        for (String wrong : List.of("#36c", "#zzzzzz", "", "#3366cc0")) assertTrue(Hsv.parse(wrong).isEmpty(), wrong);
    }

    @Test void writesSixDigits() { assertEquals("#00000F", Hsv.hex(15)); }
}
