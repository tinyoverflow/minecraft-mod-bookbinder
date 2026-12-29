package me.tinyoverflow.bookbinder.gametest;

import static me.tinyoverflow.bookbinder.gametest.SkinGameTest.check;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import me.tinyoverflow.bookbinder.api.BookbinderScreen;
import me.tinyoverflow.bookbinder.api.Design;
import me.tinyoverflow.bookbinder.api.settings.BookbinderSettings;
import me.tinyoverflow.bookbinder.example.NoteBook;
import me.tinyoverflow.bookbinder.internal.BookHeight;
import me.tinyoverflow.bookbinder.internal.Config;
import me.tinyoverflow.bookbinder.internal.ToastOverlay;
import me.tinyoverflow.bookbinder.internal.Updates;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.gui.screens.ConfirmLinkScreen;
import net.minecraft.client.gui.screens.TitleScreen;

/** Asks a server of its own for updates, never the real ones. */
public final class UpdateGameTest implements FabricClientGameTest {
    private static final String EXAMPLE = "bookbinder-example";
    private final List<String> asked = new CopyOnWriteArrayList<>();
    private volatile String modrinth = "[]";

    @Override
    public void runTest(ClientGameTestContext context) {
        HttpServer server;
        try {
            server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        server.createContext("/", exchange -> {
            String path = exchange.getRequestURI().getPath();
            asked.add(path);
            // The highest one is for another version of the game.
            String text = path.startsWith("/github/") ? "[{\"tag_name\": \"v1.4.0\"}, {\"tag_name\": \"v2.0.0\"}]"
                : path.startsWith("/files/") ? "{\"depends\": {\"minecraft\": \"" + (path.contains("v2.0.0") ? "~99.1" : "*") + "\"}}" : modrinth;
            byte[] answer = text.getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200, answer.length);
            exchange.getResponseBody().write(answer);
            exchange.close();
        });
        server.start();
        try {
            var driver = new Driver(context);
            driver.window(1920, 1080, 3);
            context.setScreen(TitleScreen::new);
            String address = "http://" + server.getAddress().getHostString() + ":" + server.getAddress().getPort();
            URI github = URI.create(address + "/github/");
            URI files = URI.create(address + "/files/");
            URI other = URI.create(address + "/modrinth/");

            context.runOnClient(client -> {
                // It may still know this from the last run.
                Config.get().setUpdateTold(EXAMPLE, "");
                Config.get().setUpdateToast(true);
                Config.get().setUpdateCheck(false);
                Updates.check(github, files, other);
            });
            context.waitTicks(20);
            check(asked.isEmpty(), "Asked although it is turned off: " + asked);

            context.runOnClient(client -> {
                Config.get().setUpdateCheck(true);
                Updates.check(github, files, other);
            });
            context.waitFor(client -> Updates.of(EXAMPLE) != null);
            context.waitTicks(15);
            context.takeScreenshot("update-toast");
            check(asked.equals(List.of("/github/repos/bookbinder-example/bookbinder-example/releases", "/files/bookbinder-example/bookbinder-example/v2.0.0/fabric/fabric.mod.json",
                "/files/bookbinder-example/bookbinder-example/v1.4.0/fabric/fabric.mod.json", "/modrinth/project/example/version")), "Asked for " + asked);
            context.runOnClient(client -> {
                check(Updates.of(EXAMPLE).modrinth() == null, "It is not on Modrinth");
                check(toasts() == 1, "No toast");
                ToastOverlay.get().close("bookbinder", "updates");
            });

            modrinth = "[{\"id\": \"abc\", \"version_number\": \"1.4.0\"}]";
            context.runOnClient(client -> Updates.check(github, files, other));
            context.waitFor(client -> Updates.of(EXAMPLE).modrinth() != null);
            context.waitTicks(20);
            context.runOnClient(client -> check(toasts() == 0, "Told twice about the same version"));

            try (var game = context.worldBuilder().create()) {
                context.setScreen(NoteBook::new);
                context.waitTicks(10);
                context.takeScreenshot("update-tab");
                context.setScreen(() -> null);
            }
            context.setScreen(() -> BookbinderSettings.createScreen(null, EXAMPLE));
            context.waitTicks(10);
            context.takeScreenshot("update-chapter");
            // Above the button for all settings, at the bottom of the left page.
            int height = context.computeOnClient(client -> BookbinderScreen.getBookHeight());
            driver.click(100, height - 16 - 38 + 8);
            context.waitTicks(15);
            context.takeScreenshot("update-links");
            int y = findLink(context, driver);
            check(y > 0, "No link to Modrinth");
            smallest(context, driver);
        } finally {
            server.stop(0);
            context.runOnClient(client -> {
                Config.get().setUpdateCheck(true);
                Updates.refresh();
            });
            context.setScreen(TitleScreen::new);
        }
    }

    /** Everything has to fit into the lowest book too, with the longer German texts. */
    private static void smallest(ClientGameTestContext context, Driver driver) {
        var design = context.computeOnClient(client -> Config.get().design());
        var height = context.computeOnClient(client -> Config.get().bookHeight());
        language(context, "de_de");
        context.runOnClient(client -> {
            Config.get().setDesign(Design.LIGHT);
            Config.get().setBookHeight(BookHeight.COMPACT);
        });
        driver.window(1280, 720, 3);
        context.setScreen(() -> BookbinderSettings.createScreen(null, EXAMPLE));
        context.waitTicks(10);
        driver.click(100, context.computeOnClient(client -> BookbinderScreen.getBookHeight()) - 16 - 38 + 8);
        context.waitTicks(15);
        context.takeScreenshot("update-links-small");
        language(context, "en_us");
        context.runOnClient(client -> {
            Config.get().setDesign(design);
            Config.get().setBookHeight(height);
        });
    }

    private static void language(ClientGameTestContext context, String code) {
        var loading = context.computeOnClient(client -> {
            client.getLanguageManager().setSelected(code);
            client.options.languageCode = code;
            return client.reloadResourcePacks();
        });
        context.waitFor(client -> loading.isDone() && client.gui.overlay() == null, 1200);
    }

    private static long toasts() {
        return ToastOverlay.get().visible().stream().filter(it -> "updates".equals(it.content().toast().getId())).count();
    }

    /** Clicks its way down the right page until Minecraft asks whether the link may be opened. */
    private static int findLink(ClientGameTestContext context, Driver driver) {
        for (int y = 60; y < 140; y += 8) {
            driver.click(352, y);
            context.waitTicks(2);
            if (!context.computeOnClient(client -> client.gui.screen() instanceof ConfirmLinkScreen)) continue;
            context.takeScreenshot("update-confirm");
            return y;
        }
        return -1;
    }
}
