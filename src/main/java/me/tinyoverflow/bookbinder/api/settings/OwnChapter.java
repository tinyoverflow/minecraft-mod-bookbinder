package me.tinyoverflow.bookbinder.api.settings;

import java.util.List;
import java.util.Locale;
import java.util.TreeSet;
import me.tinyoverflow.bookbinder.api.BookInfo;
import me.tinyoverflow.bookbinder.api.Design;
import me.tinyoverflow.bookbinder.api.Skins;
import me.tinyoverflow.bookbinder.api.TabSide;
import me.tinyoverflow.bookbinder.api.widget.NumberRange;
import me.tinyoverflow.bookbinder.internal.AllMods;
import me.tinyoverflow.bookbinder.internal.BookHeight;
import me.tinyoverflow.bookbinder.internal.Config;
import me.tinyoverflow.bookbinder.internal.NoteOpening;
import me.tinyoverflow.bookbinder.internal.PickerPlace;
import me.tinyoverflow.bookbinder.internal.ToastPosition;
import me.tinyoverflow.bookbinder.internal.Updates;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/** What applies to all mods: the look, the tabs, the toasts and the updates. */
final class OwnChapter {

    private OwnChapter() {}

    private static MutableComponent tr(String key, Object... values) {
        return Component.translatable("bookbinder.settings." + key, values);
    }

    private static Component name(String key, Enum<?> value) {
        return tr(key + "." + value.name().toLowerCase(Locale.ROOT));
    }

    static SettingsChapter create() {
        var config = Config.get();
        var chapter = new SettingsChapter();
        chapter.addCategory("look", tr("general")).setDescription(tr("look.description")).add(
            Setting.choice(tr("design"), List.of(Design.values()), it -> name("design", it), SettingValue.of(Design.LIGHT, Skins::getDesign, config::setDesign))
                .setDescription(it -> it == Design.PACK && Skins.isServerOverride() ? tr("design.server") : tr("design." + it.name().toLowerCase(Locale.ROOT) + ".description")),
            Setting.choice(tr("height"), List.of(BookHeight.values()), it -> name("height", it), SettingValue.of(BookHeight.AUTOMATIC, config::bookHeight, config::setBookHeight))
                .setDescription(it -> tr("height." + it.name().toLowerCase(Locale.ROOT) + ".description")),
            Setting.toggle(tr("animations"), SettingValue.of(true, config::animations, config::setAnimations)).setDescription(tr("animations.description")),
            Setting.choice(tr("notes"), List.of(NoteOpening.values()), it -> name("notes", it), SettingValue.of(NoteOpening.FADE, config::noteOpening, config::setNoteOpening))
                .setDescription(it -> tr("notes." + it.name().toLowerCase(Locale.ROOT) + ".description")),
            Setting.choice(tr("all_mods"), List.of(AllMods.values()), it -> name("all_mods", it), SettingValue.of(AllMods.AUTOMATIC, config::allMods, config::setAllMods))
                .setDescription(it -> tr("all_mods." + it.name().toLowerCase(Locale.ROOT) + ".description")));
        chapter.addCategory("tabs", tr("tabs")).setGroup(tr("usage")).setDescription(tr("tabs.description")).add(
            Setting.choice(tr("tabs.side"), List.of(TabSide.values()), it -> name("tabs.side", it), SettingValue.of(TabSide.LEFT, config::tabSide, config::setTabSide))
                .setDescription(tr("tabs.side.description")));
        chapter.addCategory("files", tr("files")).setGroup(tr("usage")).setDescription(tr("files.description")).add(
            Setting.choice(tr("files.place"), List.of(PickerPlace.values()), it -> name("files.place", it), SettingValue.of(PickerPlace.BOOK, config::filePicker, config::setFilePicker))
                .setDescription(it -> tr("files.place." + it.name().toLowerCase(Locale.ROOT) + ".description")));
        var toasts = chapter.addCategory("toasts", tr("toasts")).setGroup(tr("notices")).setDescription(tr("toasts.description")).add(
            Setting.choice(tr("toasts.position"), List.of(ToastPosition.values()), it -> name("toasts.position", it), SettingValue.of(ToastPosition.TOP_RIGHT, config::toastPosition, config::setToastPosition))
                .setDescription(tr("toasts.position.description")),
            Setting.slider(tr("toasts.seconds"), new NumberRange(2, 15, 1), it -> tr("seconds", it), SettingValue.of(Config.DEFAULT_SECONDS, config::toastSeconds, config::setToastSeconds))
                .setDescription(tr("toasts.seconds.description")));
        var mods = new TreeSet<>(Registry.ids());
        mods.addAll(config.toastsDisabled());
        for (String mod : mods) {
            String name = Registry.nameOf(mod);
            toasts.add(Setting.toggle(Component.literal(name), SettingValue.of(true, () -> config.toastsEnabled(mod), it -> config.setToastsEnabled(mod, it)))
                .setDescription(tr("toasts.mod.description", name)));
        }
        chapter.addCategory("updates", tr("updates")).setGroup(tr("notices")).setDescription(tr("updates.description")).add(
            Setting.toggle(tr("updates.check"), SettingValue.of(true, config::updateCheck, it -> {
                config.setUpdateCheck(it);
                Updates.refresh();
            })).setDescription(tr("updates.check.description")),
            Setting.toggle(tr("updates.toast"), SettingValue.of(true, config::updateToast, config::setUpdateToast))
                .setDescription(tr("updates.toast.description")).setVisible(config::updateCheck));
        for (BookInfo book : Registry.books()) {
            chapter.addCategory("book." + book.getId(), book.getTitle()).setGroup(tr("books")).setDescription(tr("books.description"))
                .setPage(() -> new TabsPage(book).getPage(), book.getTabs().stream().map(BookInfo.Tab::getTitle).toArray(Component[]::new));
        }
        return chapter;
    }
}
