package io.github.tinyoverflow.bookbinder.api;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.function.ToIntFunction;
import org.junit.jupiter.api.Test;

class TextLayoutTest {
    private final ToIntFunction<String> width = String::length;

    private String fit(String text, int max) { return TextLayout.fit(text, max, width); }
    private List<String> wrap(String text, int max) { return TextLayout.wrap(text, max, width, 2); }

    @Test void keepsShortText() { assertEquals("Fass", fit("Fass", 10)); }
    @Test void endsLongTextWithEllipsis() { assertEquals("Kupferlag…", fit("Kupferlager Süd", 10)); }
    @Test void hasNoSpaceBeforeTheEllipsis() { assertEquals("Lager…", fit("Lager Süden", 7)); }
    @Test void doesNotSplitSurrogatePairs() { assertEquals("ab…", fit("ab😀cd", 4)); }
    @Test void wrapsAtWords() { assertEquals(List.of("Gewachster", "Kupferblock"), wrap("Gewachster Kupferblock", 12)); }
    @Test void shortensTheLastLine() { assertEquals(List.of("Gewachster", "geschnitte…"), wrap("Gewachster geschnittener Kupferblock", 11)); }
    @Test void shortensAWordThatIsTooLong() { assertEquals(List.of("Donaudamp…"), wrap("Donaudampfschiff", 10)); }
    @Test void endsAtWidthZero() { assertEquals("", fit("abc", 0)); }
}
