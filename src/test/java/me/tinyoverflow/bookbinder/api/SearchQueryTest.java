package me.tinyoverflow.bookbinder.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import me.tinyoverflow.bookbinder.api.SearchQuery.Range;
import org.junit.jupiter.api.Test;

class SearchQueryTest {
    @Test void everyWordHasToMatchSomewhere() {
        assertTrue(SearchQuery.of("wande kiste").matches("Kiste", "Durch Wände"));
        assertFalse(SearchQuery.of("wande fass").matches("Kiste", "Durch Wände"));
        assertTrue(SearchQuery.of("  ").matches("x"));
        assertTrue(SearchQuery.of("  ").isEmpty());
    }

    @Test void remembersWhatWasTyped() {
        assertEquals(" Wände  K", SearchQuery.of(" Wände  K").getText());
        assertEquals("", SearchQuery.EMPTY.getText());
    }

    @Test void marksUseThePositionsOfTheOriginalText() {
        assertEquals(List.of(new Range(6, 11)), SearchQuery.of("wande").marks("Durch Wände"));
        assertEquals(List.of(new Range(6, 12)), SearchQuery.of("wande").marks("Durch Wa\u0308nde"));
        assertEquals(List.of(new Range(0, 2), new Range(3, 5)), SearchQuery.of("ab").marks("ab ab"));
        assertEquals(List.of(new Range(2, 3)), SearchQuery.of("a").marks("😀a"));
    }

    @Test void overlappingMarksAreJoined() {
        assertEquals(List.of(new Range(0, 5)), SearchQuery.of("kis iste").marks("Kiste"));
    }

    /** Hangul syllables fall apart into letters, not into a letter and an accent. */
    @Test void keepsOtherScriptsApart() {
        assertFalse(SearchQuery.of("가").matches("검"));
        assertTrue(SearchQuery.of("검").matches("다이아몬드 검"));
    }

    @Test void findsNameAndIdWithTypos() {
        for (String query : List.of("sword", "diamond_sw", "daimantschwert", "Diamant", "diamond sword")) {
            assertTrue(SearchQuery.of(query).rate("Diamantschwert", "diamond_sword").isPresent(), query);
        }
        assertTrue(SearchQuery.of("redstnoe").rate("Redstone", "redstone").isPresent());
        assertTrue(SearchQuery.of("xyzq").rate("Diamant", "diamond").isEmpty());
    }

    @Test void shortWordsHaveToMatchExactly() {
        assertTrue(SearchQuery.of("eo").rate("Ei", "egg").isEmpty());
    }

    @Test void exactHitsAreBetter() {
        int start = SearchQuery.of("diamant").rate("Diamant").getAsInt();
        int inside = SearchQuery.of("mant").rate("Diamant").getAsInt();
        int typo = SearchQuery.of("daimant").rate("Diamant").getAsInt();
        assertTrue(start < inside && inside < typo);
    }
}
