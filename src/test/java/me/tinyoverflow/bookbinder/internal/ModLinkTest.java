package me.tinyoverflow.bookbinder.internal;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ModLinkTest {
    private static void check(List<String> expected, Map<String, String> links, String modrinth) {
        assertEquals(expected, ModLink.of(links, modrinth).stream().map(it -> it.kind() + " " + it.address()).toList());
    }

    @Test
    void allKnownPagesHaveAButton() {
        check(List.of("MODRINTH https://modrinth.com/mod/abc", "GITHUB https://github.com/someone/a-mod", "ISSUES https://github.com/someone/a-mod/issues", "WIKI https://example.com/wiki",
                "DISCORD https://discord.gg/abc", "HOMEPAGE https://example.com"),
            Map.of("homepage", "https://example.com", "discord", "https://discord.gg/abc", "wiki", "https://example.com/wiki", "issues", "https://github.com/someone/a-mod/issues", "sources", "https://github.com/someone/a-mod", "email", "a@example.com"), "abc");
    }

    @Test
    void theHomepageCanBeAnyOfThem() {
        check(List.of("MODRINTH https://modrinth.com/mod/abc"), Map.of("homepage", "https://modrinth.com/mod/abc"), null);
        check(List.of("GITHUB https://github.com/someone/a-mod"), Map.of("homepage", "https://github.com/someone/a-mod", "sources", "https://github.com/someone/a-mod"), null);
        check(List.of("SOURCES https://example.com/a"), Map.of("homepage", "https://example.com/a", "sources", "https://example.com/a"), null);
    }

    @Test
    void onlyPagesInTheWeb() {
        check(List.of(), Map.of("homepage", "file:///etc/passwd", "issues", "mailto:a@example.com", "wiki", "not an address", "sources", "https:"), null);
    }
}
