package me.tinyoverflow.bookbinder.gametest;

import java.util.List;
import me.tinyoverflow.bookbinder.api.BookInfo;
import me.tinyoverflow.bookbinder.api.BookbinderMod;
import me.tinyoverflow.bookbinder.api.settings.Setting;
import me.tinyoverflow.bookbinder.api.settings.SettingValue;
import me.tinyoverflow.bookbinder.api.settings.SettingsChapter;
import net.minecraft.network.chat.Component;

/** A mod that fails in the settings, at a place the test chooses. */
public final class BrokenSettings implements BookbinderMod {
    enum Failure { CREATE, READ, WRITE, EXPLAIN, PAGE }

    static Failure failure = Failure.CREATE;

    private static <T> T failIf(Failure now, T value) {
        if (failure == now) throw new IllegalStateException("Broken on purpose: " + now);
        return value;
    }

    @Override
    public SettingsChapter createSettings() {
        var chapter = failIf(Failure.CREATE, new SettingsChapter());
        chapter.addCategory("first", Component.literal("First")).add(
            Setting.toggle(Component.literal("Switch"), SettingValue.of(true, () -> failIf(Failure.READ, true), value -> failIf(Failure.WRITE, value)))
                .setDescription(value -> failIf(Failure.EXPLAIN, Component.literal("Explained"))));
        chapter.addCategory("page", Component.literal("Page")).setPage(() -> failIf(Failure.PAGE, null));
        return chapter;
    }

    @Override
    public List<BookInfo> getBooks() {
        throw new IllegalStateException("Broken on purpose");
    }
}
