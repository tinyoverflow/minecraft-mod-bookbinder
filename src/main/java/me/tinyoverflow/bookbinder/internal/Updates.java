package me.tinyoverflow.bookbinder.internal;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;
import me.tinyoverflow.bookbinder.api.BookToast;
import me.tinyoverflow.bookbinder.api.BookbinderMod;
import me.tinyoverflow.bookbinder.api.Toasts;
import me.tinyoverflow.bookbinder.api.UpdateSource;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.SemanticVersion;
import net.fabricmc.loader.api.Version;
import net.fabricmc.loader.api.VersionParsingException;
import net.fabricmc.loader.api.entrypoint.EntrypointContainer;
import net.fabricmc.loader.api.metadata.version.VersionPredicate;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/**
 * Asks GitHub once per start whether there are newer releases of the mods with an {@link UpdateSource}.
 * Only for a newer one it looks whether it can already be downloaded from Modrinth too.
 * Everything but {@link #ask} happens on the thread of the game.
 */
public final class Updates {
    private static final URI GITHUB = URI.create("https://api.github.com/");
    private static final URI FILES = URI.create("https://raw.githubusercontent.com/");
    private static final URI MODRINTH = URI.create("https://api.modrinth.com/v2/");
    private static final Duration PATIENCE = Duration.ofSeconds(10);
    /** So many releases at most are asked for their version of the game. */
    private static final int TRIES = 5;
    private static Map<String, Update> found = Map.of();
    /** Answers to an older question do not count anymore. */
    private static int question;

    private Updates() {}

    /** @param modrinth null while it is not there */
    public record Update(String modId, String name, String version, URI github, URI modrinth) {}

    /** A release on GitHub. */
    record Release(String tag, SemanticVersion version) {}

    private record Mod(String id, String name, UpdateSource source, SemanticVersion version) {}

    /** Null if there is nothing newer, or if that is not known. */
    public static Update of(String modId) { return modId == null ? null : found.get(modId); }

    /** While a mod is developed, its version means nothing. */
    static void start() {
        if (!FabricLoader.getInstance().isDevelopmentEnvironment()) check(GITHUB, FILES, MODRINTH);
    }

    /** After the player has changed the setting. */
    public static void refresh() {
        question++;
        found = Map.of();
        start();
    }

    /**
     * All addresses need a slash at the end.
     *
     * @param files where the files of the repositories are
     */
    public static void check(URI github, URI files, URI modrinth) {
        int asked = ++question;
        if (!Config.get().updateCheck()) return;
        var mods = mods();
        if (mods.isEmpty()) return;
        Version game = FabricLoader.getInstance().getModContainer("minecraft").orElseThrow().getMetadata().getVersion();
        Thread.ofVirtual().name("Bookbinder updates").start(() -> {
            var all = ask(github, files, modrinth, mods, game);
            Minecraft.getInstance().execute(() -> {
                if (asked == question) take(all);
            });
        });
    }

    private static void take(Map<String, Update> all) {
        found = all;
        var config = Config.get();
        var fresh = all.values().stream().filter(it -> !it.version().equals(config.updateTold(it.modId()))).toList();
        if (fresh.isEmpty() || !config.updateToast()) return;
        // Only once for each version, the mark in the book stays.
        fresh.forEach(it -> config.setUpdateTold(it.modId(), it.version()));
        String names = fresh.stream().map(it -> it.name() + " " + it.version()).collect(Collectors.joining(", "));
        Toasts.show(BookToast.of("bookbinder", Component.translatable("bookbinder.update")).text(Component.literal(names)).id("updates"));
    }

    /** Where the updates of a mod are, null if it does not say so. */
    public static UpdateSource sourceOf(String modId) {
        for (var entry : FabricLoader.getInstance().getEntrypointContainers("bookbinder", BookbinderMod.class)) {
            if (!entry.getProvider().getMetadata().getId().equals(modId)) continue;
            var source = sourceOf(entry);
            if (source != null) return source;
        }
        return null;
    }

    private static UpdateSource sourceOf(EntrypointContainer<BookbinderMod> entry) {
        try {
            return entry.getEntrypoint().getUpdates();
        } catch (Throwable e) {
            if (Errors.isFatal(e)) throw e;
            BookbinderClient.LOGGER.error("{} could not say where its updates are", entry.getProvider().getMetadata().getId(), e);
            return null;
        }
    }

    /** All mods that take part. Leaves out those that fail. */
    private static List<Mod> mods() {
        var all = new LinkedHashMap<String, Mod>();
        for (var entry : FabricLoader.getInstance().getEntrypointContainers("bookbinder", BookbinderMod.class)) {
            var data = entry.getProvider().getMetadata();
            var source = sourceOf(entry);
            if (source == null) continue;
            if (data.getVersion() instanceof SemanticVersion version) all.putIfAbsent(data.getId(), new Mod(data.getId(), data.getName(), source, version));
            else BookbinderClient.LOGGER.warn("Updates of {} need a version like 1.2.3", data.getId());
        }
        return List.copyOf(all.values());
    }

    /** Nothing else may get into an address. */
    private static boolean isId(String text) { return text.matches("[A-Za-z0-9_-]{1,64}"); }

    private static Map<String, Update> ask(URI github, URI files, URI modrinth, List<Mod> mods, Version game) {
        var all = new TreeMap<String, Update>();
        try (var client = HttpClient.newBuilder().connectTimeout(PATIENCE).followRedirects(HttpClient.Redirect.NORMAL).build()) {
            for (Mod mod : mods) {
                String repository = mod.source().getRepository();
                var releases = newer(load(client, github.resolve("repos/" + repository + "/releases?per_page=30")), mod.version());
                Release newest = null;
                for (Release it : releases.subList(0, Math.min(TRIES, releases.size()))) {
                    if (!isFor(load(client, files.resolve(repository + "/" + it.tag() + "/" + mod.source().getMetadata())), game)) continue;
                    newest = it;
                    break;
                }
                if (newest == null) continue;
                String project = mod.source().getModrinth();
                String id = project == null ? null : find(load(client, modrinth.resolve("project/" + project + "/version?include_changelog=false")), newest.version());
                all.put(mod.id(), new Update(mod.id(), mod.name(), newest.version().getFriendlyString(),
                    URI.create("https://github.com/" + repository + "/releases/tag/" + newest.tag()),
                    id == null ? null : URI.create("https://modrinth.com/mod/" + project + "/version/" + id)));
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        return all;
    }

    /** Empty if that is not possible. Nobody needs to know that the player is offline, or that a project is not public yet. */
    private static JsonElement load(HttpClient client, URI address) throws InterruptedException {
        try {
            var request = HttpRequest.newBuilder(address).timeout(PATIENCE).header("User-Agent", "minecraft-mod-bookbinder").build();
            var response = client.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() == 200) return JsonParser.parseString(response.body());
            BookbinderClient.LOGGER.debug("{} answers with {}", address, response.statusCode());
        } catch (IOException | RuntimeException e) {
            BookbinderClient.LOGGER.debug("Could not load {}", address, e);
        }
        return new JsonArray();
    }

    /** All releases above the installed version, the highest one first. Betas are only for players who already have one. */
    static List<Release> newer(JsonElement answer, SemanticVersion installed) {
        if (!(answer instanceof JsonArray releases)) return List.of();
        boolean betas = installed.getVersionComponent(0) == 0 || installed.getPrereleaseKey().isPresent();
        var all = new ArrayList<Release>();
        for (JsonElement it : releases) {
            if (!(it instanceof JsonObject release) || isTrue(release, "draft") || isTrue(release, "prerelease") && !betas) continue;
            String tag = text(release, "tag_name");
            SemanticVersion number = parse(tag);
            if (number != null && tag.matches("[\\w.+-]+") && number.compareTo((Version) installed) > 0) all.add(new Release(tag, number));
        }
        all.sort((a, b) -> b.version().compareTo((Version) a.version()));
        return all;
    }

    /** Whether a release is made for this version of the game. The same rule decides whether Fabric would start it. */
    static boolean isFor(JsonElement mod, Version game) {
        try {
            JsonElement wanted = mod.getAsJsonObject().getAsJsonObject("depends").get("minecraft");
            // Several ones are alternatives.
            for (JsonElement it : wanted instanceof JsonArray some ? some : List.of(wanted)) if (VersionPredicate.parse(it.getAsString()).test(game)) return true;
            return false;
        } catch (VersionParsingException | RuntimeException e) {
            // It does not say so, or in a way that only its build understands.
            return false;
        }
    }

    /** The id of a version on Modrinth, or null. */
    static String find(JsonElement answer, SemanticVersion wanted) {
        if (!(answer instanceof JsonArray versions)) return null;
        for (JsonElement it : versions) {
            if (!(it instanceof JsonObject version)) continue;
            SemanticVersion number = parse(text(version, "version_number"));
            if (number != null && number.compareTo((Version) wanted) == 0 && isId(text(version, "id"))) return text(version, "id");
        }
        return null;
    }

    private static boolean isTrue(JsonObject json, String name) { return text(json, name).equals("true"); }

    private static String text(JsonObject json, String name) {
        return json.get(name) != null && json.get(name).isJsonPrimitive() ? json.get(name).getAsString() : "";
    }

    /** Null if nobody can say whether it is newer than another one. */
    private static SemanticVersion parse(String text) {
        try {
            return SemanticVersion.parse(text.replaceFirst("^v", ""));
        } catch (VersionParsingException e) {
            return null;
        }
    }
}
