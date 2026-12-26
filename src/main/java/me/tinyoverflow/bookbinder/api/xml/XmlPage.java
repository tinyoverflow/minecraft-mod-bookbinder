package me.tinyoverflow.bookbinder.api.xml;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;
import me.tinyoverflow.bookbinder.api.BookNote;
import me.tinyoverflow.bookbinder.api.BookPage;
import me.tinyoverflow.bookbinder.api.BookToast;
import me.tinyoverflow.bookbinder.api.Pen;
import me.tinyoverflow.bookbinder.api.Toasts;
import me.tinyoverflow.bookbinder.api.widget.BookWidget;
import me.tinyoverflow.bookbinder.api.widget.Column;
import me.tinyoverflow.bookbinder.api.widget.Paragraph;
import me.tinyoverflow.bookbinder.internal.Reloads;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.resources.Resource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * A page that is described in {@code assets/<mod>/bookbinder/<name>.xml}. {@code {Binding name}} in the file means a public
 * field, getter or method of the model. Values are read with every frame, so the model does not have to report changes.
 *
 * <p>F3+T loads the file again. If there is a mistake in it, the page shows it instead of crashing the game.
 */
public final class XmlPage implements BookPage {
    private static final Logger LOGGER = LoggerFactory.getLogger("Bookbinder");

    private final Identifier id;
    private final Object model;
    private final boolean right;
    private final List<Consumer<XmlPage>> listeners = new ArrayList<>();
    private int loaded = -1;
    private boolean works;
    private BookPage page = EMPTY;
    private Map<String, BookWidget> named = Map.of();
    private List<Runnable> updates = List.of();

    private XmlPage(Identifier id, Object model, boolean right) {
        this.id = Objects.requireNonNull(id, "id");
        this.model = Objects.requireNonNull(model, "model");
        this.right = right;
    }

    /** @param model any object. Its class has to say the types of lists, so {@code List<Chest>} and not {@code List<?>}, for mistakes to be found when the file is loaded */
    public static XmlPage left(Identifier id, Object model) {
        return new XmlPage(id, model, false);
    }

    public static XmlPage right(Identifier id, Object model) {
        return new XmlPage(id, model, true);
    }

    /**
     * Checks a file without the game, for unit tests of your mod. It has to be in the resources of the class path.
     * Only the game knows which items there are, so a wrong id is not found.
     *
     * @throws XmlException if something is wrong
     */
    public static void check(Identifier id, Class<?> model) {
        new XmlBuilder(file -> {
            try (InputStream stream = model.getClassLoader().getResourceAsStream("assets/" + file.getNamespace() + "/" + file.getPath())) {
                return stream == null ? null : new String(stream.readAllBytes(), StandardCharsets.UTF_8);
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }, item -> true).check(id, Value.of(model, () -> null));
    }

    /**
     * The widget with that {@code Name}. After F3+T there are new ones, so use {@link #onLoaded} for what you do with them.
     *
     * @return empty if there is none, for example because a resource pack replaced the file
     */
    public <W extends BookWidget> Optional<W> find(String name, Class<W> type) {
        load();
        return Optional.ofNullable(named.get(name)).filter(type::isInstance).map(type::cast);
    }

    /** Called whenever the file was loaded. */
    public XmlPage onLoaded(Consumer<XmlPage> listener) {
        listeners.add(listener);
        if (works) listener.accept(this);
        return this;
    }

    private void load() {
        int now = Reloads.count;
        if (loaded == now) return;
        loaded = now;
        var before = new Object[] {page, named, updates};
        try {
            var builder = new XmlBuilder(XmlPage::read, BuiltInRegistries.ITEM::containsKey);
            var built = builder.page(id, Value.of(model.getClass(), () -> model));
            show(built.title().has("Title") ? built.title().text("Title") : null, built.content(), built.note());
            named = builder.named;
            updates = builder.updates;
            updates.forEach(Runnable::run);
            for (var listener : listeners) listener.accept(this);
            works = true;
        } catch (RuntimeException | LinkageError | StackOverflowError e) {
            log("loaded", e);
            if (works) restore(before, e);
            else showMistake(e);
        }
    }

    private void log(String action, Throwable e) {
        LOGGER.error("The page {} could not be {}{}", id, action, e instanceof XmlException ? ": " + e.getMessage() : "", e instanceof XmlException && e.getCause() == null ? null : e);
    }

    @SuppressWarnings("unchecked")
    private void restore(Object[] before, Throwable e) {
        page = (BookPage) before[0];
        named = (Map<String, BookWidget>) before[1];
        updates = (List<Runnable>) before[2];
        Toasts.show(BookToast.of(id.getNamespace(), Component.translatable("bookbinder.xml.kept")).text(Component.literal(messageOf(e))).id("bookbinder.xml." + id));
    }

    private void showMistake(Throwable e) {
        works = false;
        named = Map.of();
        updates = List.of();
        show(() -> Component.translatable("bookbinder.xml.broken"), new Column(4).setScrolling().add(new Paragraph(() -> Component.literal(messageOf(e)))), null);
    }

    private void show(Supplier<Component> title, BookWidget content, BookNote<?> note) {
        if (title == null) page = right ? BookPage.right(content) : BookPage.left(content);
        else page = right ? BookPage.right(title, content) : BookPage.left(title, content);
        if (note != null) page = page.withNote(note);
    }

    private static String messageOf(Throwable e) {
        return e instanceof XmlException ? e.getMessage() : e.toString();
    }

    /** The file of the uppermost resource pack. Servers must not change what the buttons of a mod say. */
    private static String read(Identifier file) {
        Function<Resource, PackSource> source = resource -> resource.source().location().source();
        return Minecraft.getInstance().getResourceManager().getResourceStack(file).reversed().stream()
            .filter(it -> source.apply(it) != PackSource.SERVER && source.apply(it) != PackSource.WORLD)
            .findFirst().map(resource -> {
                try (InputStream stream = resource.open()) {
                    return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
                } catch (IOException e) {
                    throw new UncheckedIOException(e);
                }
            }).orElse(null);
    }

    @Override
    public void draw(Pen pen, float delta) {
        load();
        try {
            updates.forEach(Runnable::run);
        } catch (RuntimeException | LinkageError | StackOverflowError e) {
            // Entries of a list are only built when they are there, so not every mistake is found while loading.
            log("shown", e);
            showMistake(e);
        }
        page.draw(pen, delta);
    }

    @Override
    public List<BookWidget> widgets() {
        load();
        return page.widgets();
    }

    @Override
    public BookNote<?> getNote() {
        load();
        return page.getNote();
    }
}
