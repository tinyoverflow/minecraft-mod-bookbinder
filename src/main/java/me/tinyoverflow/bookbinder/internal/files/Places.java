package me.tinyoverflow.bookbinder.internal.files;

import java.io.IOException;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import me.tinyoverflow.bookbinder.api.BookIcon;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Folders where players usually have their files. Slow, because it looks at all drives. */
public final class Places {
    private static final Logger LOGGER = LoggerFactory.getLogger("Bookbinder");

    /** @param key of the name, null to take the one of the folder */
    public record Place(Path path, String key, BookIcon icon) {}

    private Places() {}

    public static List<Place> find() {
        Path home = Path.of(System.getProperty("user.home")).toAbsolutePath().normalize();
        String config = System.getenv("XDG_CONFIG_HOME");
        var drives = new ArrayList<Path>();
        FileSystems.getDefault().getRootDirectories().forEach(drives::add);
        // Where Linux and macOS put what has been plugged in.
        String user = home.getFileName() == null ? "" : home.getFileName().toString();
        for (String it : List.of("/run/media/" + user, "/media/" + user, "/Volumes")) drives.addAll(inside(Path.of(it)));
        return find(home, userFolders(home, config == null || config.isEmpty() ? home.resolve(".config") : Path.of(config)), FabricLoader.getInstance().getGameDir().toAbsolutePath().normalize(), drives);
    }

    static List<Place> find(Path home, Map<String, Path> named, Path game, List<Path> drives) {
        var all = new ArrayList<Place>();
        add(all, home, "downloads", BookIcon.IMPORT, named.get("DOWNLOAD"), home.resolve("Downloads"));
        // Windows can move it into its cloud.
        add(all, home, "desktop", BookIcon.DESKTOP, named.get("DESKTOP"), home.resolve("OneDrive/Desktop"), home.resolve("Desktop"));
        add(all, home, "documents", BookIcon.FOLDER, named.get("DOCUMENTS"), home.resolve("OneDrive/Documents"), home.resolve("Documents"));
        add(all, null, "game", BookIcon.CUBE, game);
        add(all, null, "home", BookIcon.HOME, home);
        for (Path it : drives) add(all, null, it.equals(Path.of("/")) ? "drive" : null, BookIcon.DRIVE, it);
        return List.copyOf(all);
    }

    /** The first one that exists. */
    private static void add(List<Place> all, Path home, String key, BookIcon icon, Path... paths) {
        for (Path it : paths) {
            // Linux says that it is the home if there is none.
            if (it == null || it.equals(home) || !Files.isDirectory(it) || all.stream().anyMatch(other -> other.path.equals(it))) continue;
            all.add(new Place(it, key, icon));
            return;
        }
    }

    private static List<Path> inside(Path folder) {
        if (!Files.isDirectory(folder)) return List.of();
        try (var files = Files.list(folder)) {
            return files.filter(Files::isDirectory).sorted().toList();
        } catch (IOException e) {
            return List.of();
        }
    }

    /** On Linux they are called differently in every language, and there is a file with their names. */
    static Map<String, Path> userFolders(Path home, Path config) {
        var all = new HashMap<String, Path>();
        Path file = config.resolve("user-dirs.dirs");
        if (!Files.isRegularFile(file)) return all;
        try {
            for (String line : Files.readAllLines(file)) {
                var parts = line.strip().split("=", 2);
                if (parts.length < 2 || !parts[0].startsWith("XDG_") || !parts[0].endsWith("_DIR")) continue;
                String path = parts[1].replace("\"", "").replace("$HOME", home.toString());
                all.put(parts[0].substring(4, parts[0].length() - 4), Path.of(path).normalize());
            }
        } catch (IOException | InvalidPathException e) {
            LOGGER.warn("The names of the folders cannot be read", e);
        }
        return all;
    }

    /** The innermost place around a folder, null if there is none. */
    public static Place around(List<Place> all, Path folder) {
        Place best = null;
        for (Place it : all) if (folder.startsWith(it.path) && (best == null || it.path.getNameCount() > best.path.getNameCount())) best = it;
        return best;
    }
}
