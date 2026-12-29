package me.tinyoverflow.bookbinder.internal;

import java.net.URI;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import me.tinyoverflow.bookbinder.api.BookIcon;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.metadata.CustomValue;

/** A page about a mod, from {@code contact} in its {@code fabric.mod.json} or from its links for Mod Menu. */
public record ModLink(Kind kind, URI address) {
    /** In the order in which they are shown. */
    public enum Kind {
        MODRINTH(BookIcon.MODRINTH), GITHUB(BookIcon.GITHUB), SOURCES(BookIcon.CODE), ISSUES(BookIcon.BUG), WIKI(BookIcon.WIKI), DISCORD(BookIcon.DISCORD), HOMEPAGE(BookIcon.GLOBE);

        private final BookIcon icon;

        Kind(BookIcon icon) { this.icon = icon; }

        public BookIcon getIcon() { return icon; }
        /** Of the text on the button. */
        public String getKey() { return "bookbinder.link." + name().toLowerCase(Locale.ROOT); }
    }

    public static List<ModLink> of(String modId) {
        var mod = FabricLoader.getInstance().getModContainer(modId).orElse(null);
        if (mod == null) return List.of();
        var data = mod.getMetadata();
        var links = new HashMap<String, String>();
        var menu = data.getCustomValue("modmenu");
        if (menu != null && menu.getType() == CustomValue.CvType.OBJECT && menu.getAsObject().get("links") instanceof CustomValue it && it.getType() == CustomValue.CvType.OBJECT) {
            // For example modmenu.discord.
            for (var link : it.getAsObject()) if (link.getValue().getType() == CustomValue.CvType.STRING) links.put(link.getKey().replaceFirst("^modmenu\\.", ""), link.getValue().getAsString());
        }
        links.putAll(data.getContact().asMap());
        var updates = Updates.sourceOf(modId);
        return of(links, updates == null ? null : updates.getModrinth());
    }

    /** @param modrinth the project there, or null */
    static List<ModLink> of(Map<String, String> links, String modrinth) {
        var found = new EnumMap<Kind, URI>(Kind.class);
        if (modrinth != null) found.put(Kind.MODRINTH, URI.create("https://modrinth.com/mod/" + modrinth));
        for (String name : List.of("modrinth", "sources", "issues", "wiki", "discord", "homepage")) {
            URI address = parse(links.get(name));
            if (address != null) found.putIfAbsent(kind(name, address), address);
        }
        // Many mods have the same address as their homepage and their sources.
        var known = new HashSet<URI>();
        return found.entrySet().stream().filter(it -> known.add(it.getValue())).map(it -> new ModLink(it.getKey(), it.getValue())).toList();
    }

    private static Kind kind(String name, URI address) {
        boolean github = isAt(address, "github.com");
        return switch (name) {
            case "modrinth" -> Kind.MODRINTH;
            case "sources" -> github ? Kind.GITHUB : Kind.SOURCES;
            case "issues" -> Kind.ISSUES;
            case "wiki" -> Kind.WIKI;
            case "discord" -> Kind.DISCORD;
            default -> isAt(address, "modrinth.com") ? Kind.MODRINTH : github ? Kind.GITHUB : Kind.HOMEPAGE;
        };
    }

    private static boolean isAt(URI address, String host) {
        return address.getHost().equalsIgnoreCase(host) || address.getHost().equalsIgnoreCase("www." + host);
    }

    /** Null if it is not a page in the web. */
    private static URI parse(String text) {
        if (text == null) return null;
        try {
            var address = URI.create(text.strip());
            boolean web = "https".equalsIgnoreCase(address.getScheme()) || "http".equalsIgnoreCase(address.getScheme());
            return web && address.getHost() != null ? address : null;
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
