package me.tinyoverflow.bookbinder.api;

import java.nio.ByteBuffer;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import org.lwjgl.sdl.SDLDialog;
import org.lwjgl.sdl.SDLError;
import org.lwjgl.sdl.SDL_DialogFileCallback;
import org.lwjgl.sdl.SDL_DialogFileFilter;
import org.lwjgl.system.MemoryUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** The window of the operating system where the player chooses files. The game goes on meanwhile. Immutable, every method returns a changed copy. */
public final class FileChooser {
    private static final Logger LOGGER = LoggerFactory.getLogger("Bookbinder");
    private static boolean open;

    private final Consumer<List<Path>> onChosen;
    private Runnable onFailed = () -> {};
    private String kind;
    private List<String> endings = List.of();
    private boolean many;

    private FileChooser(Consumer<List<Path>> onChosen) {
        this.onChosen = Objects.requireNonNull(onChosen, "chosen");
    }

    /** Called with at least one file, on the thread of the game. Not called if the player cancels. The screen can be another one by then. */
    public static FileChooser of(Consumer<List<Path>> onChosen) { return new FileChooser(onChosen); }

    private FileChooser copy() {
        var copy = new FileChooser(onChosen);
        copy.onFailed = onFailed;
        copy.kind = kind;
        copy.endings = endings;
        copy.many = many;
        return copy;
    }

    /**
     * Shows only files with one of these endings. Some systems still let the player choose others, so check what you get.
     *
     * @param kind what such files are, for example "Schematics"
     * @param endings with or without the dot
     */
    public FileChooser withEndings(Component kind, List<String> endings) {
        if (endings.isEmpty()) throw new IllegalArgumentException("There are no endings");
        var copy = copy();
        copy.kind = kind.getString();
        copy.endings = endings.stream().map(it -> it.startsWith(".") ? it.substring(1) : it).toList();
        for (String it : copy.endings) if (!it.matches("[A-Za-z0-9_.-]+")) throw new IllegalArgumentException("Not an ending: " + it);
        return copy;
    }

    /** The player can choose more than one file. */
    public FileChooser withMany() {
        var copy = copy();
        copy.many = true;
        return copy;
    }

    /** If the system has no such window, for example on a small Linux without a desktop. */
    public FileChooser onFailed(Runnable onFailed) {
        var copy = copy();
        copy.onFailed = Objects.requireNonNull(onFailed, "failed");
        return copy;
    }

    /** Only on the thread of the game. Does nothing while there is such a window already. */
    public void show() {
        Minecraft client = Minecraft.getInstance();
        if (!client.isSameThread()) throw new IllegalStateException("Only on the thread of the game");
        if (open) return;
        open = true;
        // All of it is needed until the player has decided.
        var name = kind == null ? null : MemoryUtil.memUTF8(kind);
        var pattern = kind == null ? null : MemoryUtil.memUTF8(String.join(";", endings));
        var filters = kind == null ? null : SDL_DialogFileFilter.calloc(1);
        if (filters != null) filters.get(0).set(name, pattern);
        var callback = new SDL_DialogFileCallback[1];
        // Some systems answer on another thread, and the list is gone after this.
        callback[0] = SDL_DialogFileCallback.create((data, list, filter) -> {
            var files = read(list);
            String error = files == null ? SDLError.SDL_GetError() : null;
            // In the next tick, because a function cannot be freed while it runs.
            client.schedule(() -> {
                open = false;
                callback[0].free();
                if (filters != null) filters.free();
                MemoryUtil.memFree(name);
                MemoryUtil.memFree(pattern);
                if (files == null) {
                    LOGGER.warn("There is no window to choose files: {}", error);
                    onFailed.run();
                } else if (!files.isEmpty()) onChosen.accept(files);
            });
        });
        SDLDialog.SDL_ShowOpenFileDialog(callback[0], 0, client.getWindow().handle(), filters, (ByteBuffer) null, many);
    }

    /** Null if something went wrong, empty if the player has cancelled. */
    private static List<Path> read(long list) {
        if (list == 0) return null;
        var files = new ArrayList<Path>();
        for (int i = 0; ; i++) {
            long text = MemoryUtil.memGetAddress(list + (long) i * Long.BYTES);
            if (text == 0) return files;
            String file = MemoryUtil.memUTF8(text);
            // What zenity on Linux answers if the player cancels.
            if (file.isEmpty()) continue;
            try {
                files.add(Path.of(file));
            } catch (InvalidPathException e) {
                LOGGER.warn("The name of a file cannot be read", e);
            }
        }
    }
}
