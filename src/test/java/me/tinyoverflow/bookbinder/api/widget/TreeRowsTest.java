package me.tinyoverflow.bookbinder.api.widget;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.Set;
import me.tinyoverflow.bookbinder.api.SearchQuery;
import net.minecraft.SharedConstants;
import net.minecraft.network.chat.Component;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class TreeRowsTest {
    private static final Map<String, List<String>> INSIDE = Map.of("Houses", List.of("Old", "Barn"), "Old", List.of("Mill"));

    @BeforeAll
    static void start() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    private static List<String> rows(String query, String... open) {
        return TreeRows.of(List.of("Houses", "Ships", "Tower"), it -> INSIDE.getOrDefault(it, List.of()), it -> it.equals("Ships") ? TreeView.Node.of(Component.literal(it)).asBranch() : TreeView.Node.of(Component.literal(it)),
            Set.of(open)::contains, SearchQuery.of(query)).stream().map(it -> "-".repeat(it.depth()) + it.value() + (it.branch() ? "/" : "")).toList();
    }

    @Test
    void showsWhatIsInOpenEntries() {
        assertEquals(List.of("Houses/", "Ships/", "Tower"), rows(""));
        assertEquals(List.of("Houses/", "-Old/", "-Barn", "Ships/", "Tower"), rows("", "Houses"));
        assertEquals(List.of("Houses/", "-Old/", "--Mill", "-Barn", "Ships/", "Tower"), rows("", "Houses", "Old"));
        // The outer one is closed.
        assertEquals(List.of("Houses/", "Ships/", "Tower"), rows("", "Old"));
    }

    @Test
    void searchingOpensWhatIsAroundIt() {
        assertEquals(List.of("Houses/", "-Old/", "--Mill"), rows("mill"));
        assertEquals(List.of("Ships/"), rows("ships"));
        assertEquals(List.of(), rows("castle"));
    }

    @Test
    void endsIfSomethingIsInsideOfItself() {
        var rows = TreeRows.of(List.of("a"), List::of, it -> TreeView.Node.of(Component.literal(it)), it -> true, SearchQuery.EMPTY);
        assertTrue(rows.size() <= TreeRows.DEEPEST + 1);
    }
}
