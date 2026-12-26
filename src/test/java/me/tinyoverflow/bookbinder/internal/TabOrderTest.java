package me.tinyoverflow.bookbinder.internal;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class TabOrderTest {
    private static final List<String> ALL = List.of("a", "b", "c", "d");

    private static List<String> arrange(List<String> order, Set<String> hidden) {
        return new TabOrder(order, hidden).arrange(ALL, it -> it);
    }

    @Test void nothingIsChangedAtTheBeginning() { assertEquals(ALL, TabOrder.NONE.arrange(ALL, it -> it)); }
    @Test void newTabsAreAtTheEnd() { assertEquals(List.of("c", "a", "b", "d"), arrange(List.of("c", "gone", "a"), Set.of())); }
    @Test void hidesTabs() { assertEquals(List.of("d", "a"), arrange(List.of("d"), Set.of("b", "c", "gone"))); }
    @Test void oneTabIsAlwaysVisible() { assertEquals(List.of("b"), arrange(List.of("b"), Set.copyOf(ALL))); }
}
