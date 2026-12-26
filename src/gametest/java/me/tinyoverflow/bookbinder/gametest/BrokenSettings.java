package me.tinyoverflow.bookbinder.gametest;

import java.io.IOException;
import java.util.List;
import me.tinyoverflow.bookbinder.api.BookInfo;
import me.tinyoverflow.bookbinder.api.BookPage;
import me.tinyoverflow.bookbinder.api.BookbinderMod;
import me.tinyoverflow.bookbinder.api.settings.Setting;
import me.tinyoverflow.bookbinder.api.settings.SettingValue;
import me.tinyoverflow.bookbinder.api.settings.SettingsChapter;
import me.tinyoverflow.bookbinder.api.widget.Spacer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/** A mod that fails in the settings, at a place the test chooses. */
public final class BrokenSettings implements BookbinderMod {
    enum Failure { CREATE, READ, WRITE, EXPLAIN, PAGE, CHECKED, NO_PAGE, WIDGETS }

    static Failure failure = Failure.CREATE;

    private static <T> T failIf(Failure now, T value) {
        if (failure == now) throw new IllegalStateException("Broken on purpose: " + now);
        return value;
    }

    /** As Kotlin does it. */
    @SuppressWarnings("unchecked")
    private static <E extends Throwable> void sneak(Throwable error) throws E {
        throw (E) error;
    }

    @Override
    public SettingsChapter createSettings() {
        if (failure == Failure.CHECKED) sneak(new IOException("Broken on purpose: CHECKED"));
        var chapter = failIf(Failure.CREATE, new SettingsChapter());
        if (failure == Failure.NO_PAGE) chapter.addCategory("none", Component.literal("None")).setPage(() -> null);
        if (failure == Failure.WIDGETS) chapter.addCategory("widgets", Component.literal("Widgets")).setPage(() -> BookPage.right(new Spacer().setVisible(() -> failIf(Failure.WIDGETS, true))));
        chapter.addCategory("first", Component.literal("First")).add(
            Setting.toggle(Component.literal("Switch"), SettingValue.of(true, () -> failIf(Failure.READ, true), value -> failIf(Failure.WRITE, value)))
                .setDescription(value -> failIf(Failure.EXPLAIN, Component.literal("Explained"))));
        chapter.addCategory("page", Component.literal("Page")).setPage(() -> failIf(Failure.PAGE, null));
        return chapter;
    }

    @Override
    public List<BookInfo> getBooks() {
        if (failure == Failure.CREATE) throw new IllegalStateException("Broken on purpose");
        var twice = BookInfo.of(Identifier.fromNamespaceAndPath("broken", "book"), Component.literal("Twice"))
            .withTab(Identifier.fromNamespaceAndPath("broken", "a"), Component.literal("A")).withTab(Identifier.fromNamespaceAndPath("broken", "b"), Component.literal("B"));
        return List.of(twice, twice);
    }
}
