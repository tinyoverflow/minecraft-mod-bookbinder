package me.tinyoverflow.bookbinder.internal.files;

import java.io.IOException;
import java.nio.file.DirectoryIteratorException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

/** What is in folders. Looks in the background, because a drive can be slow or far away. */
public final class Folders {
    private static final int MOST = 10_000;

    /** @param modified in milliseconds
     *  @param size in bytes */
    public record File(Path path, String name, boolean folder, boolean hidden, long modified, long size) {}

    /** @param readable false if the system does not allow it, or if it is gone */
    public record Content(List<File> files, boolean readable) {}

    private final Executor executor;
    private final Map<Path, Content> known = new HashMap<>();
    private final Map<Path, CompletableFuture<Content>> looking = new HashMap<>();

    public Folders(Executor executor) {
        this.executor = executor;
    }

    /** Null until somebody has looked for the first time. */
    public Content get(Path folder) {
        if (!known.containsKey(folder)) look(folder);
        return known.get(folder);
    }

    /** Looks again. Until then, {@link #get} still answers with what was there before. */
    public void look(Path folder) {
        looking.computeIfAbsent(folder, it -> CompletableFuture.supplyAsync(() -> read(it), executor));
    }

    /** Whether there is something new since the last time. */
    public boolean update() {
        boolean changed = false;
        for (var it : List.copyOf(looking.entrySet())) {
            if (!it.getValue().isDone()) continue;
            looking.remove(it.getKey());
            var now = it.getValue().join();
            changed |= !now.equals(known.put(it.getKey(), now));
        }
        return changed;
    }

    static Content read(Path folder) {
        var files = new ArrayList<File>();
        try (var stream = Files.newDirectoryStream(folder)) {
            for (Path it : stream) {
                if (files.size() == MOST) break;
                try {
                    var about = Files.readAttributes(it, BasicFileAttributes.class);
                    files.add(new File(it, it.getFileName().toString(), about.isDirectory(), Files.isHidden(it), about.lastModifiedTime().toMillis(), about.size()));
                } catch (IOException | SecurityException e) {
                    // For example a link to something that is gone.
                }
            }
            return new Content(List.copyOf(files), true);
        } catch (IOException | DirectoryIteratorException | SecurityException e) {
            return new Content(List.of(), false);
        }
    }
}
