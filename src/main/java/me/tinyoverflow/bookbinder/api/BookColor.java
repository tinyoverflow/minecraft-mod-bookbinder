package me.tinyoverflow.bookbinder.api;

import java.util.List;

/** A color for bars and other small things: one from the palette that matches the book, or your own. */
public final class BookColor {
    public static final BookColor GOLD = of(0xd9a441, 0xb58a3c);
    public static final BookColor GREEN = of(0x5f9434, 0x7da84e);
    public static final BookColor RED = of(0xc8321e, 0xb8402c);
    public static final BookColor BLUE = of(0x4a7fc4, 0x4a78b0);
    public static final BookColor PURPLE = of(0x8a52b0, 0x8658a8);
    public static final BookColor ORANGE = of(0xd9702a, 0xc46a30);
    public static final BookColor GRAY = of(0x8c8478, 0x8a8178);

    /** All colors above. */
    public static final List<BookColor> PALETTE = List.of(GOLD, GREEN, RED, BLUE, PURPLE, ORANGE, GRAY);

    private final int light;
    private final int dark;

    private BookColor(int light, int dark) {
        this.light = light & 0xffffff;
        this.dark = dark & 0xffffff;
    }

    /** Your own color as {@code 0xRRGGBB}, the same in every design. */
    public static BookColor of(int color) {
        return of(color, color);
    }

    /** Your own color as {@code 0xRRGGBB} with another shade for the dark design. */
    public static BookColor of(int light, int dark) {
        return new BookColor(light, dark);
    }

    /** As {@code 0xRRGGBB}. {@link BookSkin#getColor} selects the right one. */
    public int getLight() { return light; }

    public int getDark() { return dark; }

    @Override
    public boolean equals(Object other) {
        return other instanceof BookColor color && color.light == light && color.dark == dark;
    }

    @Override
    public int hashCode() {
        return 31 * light + dark;
    }

    @Override
    public String toString() {
        return String.format("BookColor[#%06X, #%06X]", light, dark);
    }
}
