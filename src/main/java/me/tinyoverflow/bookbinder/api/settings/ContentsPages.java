package me.tinyoverflow.bookbinder.api.settings;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import me.tinyoverflow.bookbinder.api.BookPage;
import me.tinyoverflow.bookbinder.api.ButtonStyle;
import me.tinyoverflow.bookbinder.api.widget.TextStyle;
import me.tinyoverflow.bookbinder.api.widget.Align;
import me.tinyoverflow.bookbinder.api.widget.BookWidget;
import me.tinyoverflow.bookbinder.api.widget.Column;
import me.tinyoverflow.bookbinder.api.widget.EntryView;
import me.tinyoverflow.bookbinder.api.widget.Length;
import me.tinyoverflow.bookbinder.api.widget.Paragraph;
import me.tinyoverflow.bookbinder.api.widget.Row;
import me.tinyoverflow.bookbinder.api.widget.Spacer;
import me.tinyoverflow.bookbinder.api.widget.TextButton;
import me.tinyoverflow.bookbinder.api.widget.TextLine;
import me.tinyoverflow.bookbinder.internal.ModIcon;
import net.minecraft.network.chat.Component;

/** The table of contents: the mods at the left, and more about the chosen one at the right. */
final class ContentsPages implements Pages {
    private final Consumer<ModEntry> open;
    private final List<ModEntry> mods;
    private final EntryView<ModEntry> list;
    private final BookPage left;
    private final Column about = new Column(6).setAlign(Align.CENTER);
    private final BookPage right = BookPage.right(() -> Component.literal(getMod().name()), about);

    ContentsPages(Consumer<ModEntry> open) {
        this.open = open;
        var all = new ArrayList<ModEntry>();
        all.add(ModEntry.own());
        for (String id : Registry.ids()) all.add(ModEntry.of(id));
        mods = ModEntry.sort(all);
        list = new EntryView<ModEntry>(1, it -> new Row(6)
            .add(new ModIcon(16, it.id(), it.name()))
            .add(new TextLine(Component.literal(it.name())).setWidth(Length.FILL)), it -> refresh())
            .setGap(2).setPadding(3).setDoubleClick(it -> { if (it.hasChapter()) open.accept(it); });
        list.setEntries(mods);
        list.setSelected(mods.getFirst());
        left = BookPage.left(Component.translatable("bookbinder.settings.contents"), list);
        refresh();
    }

    private ModEntry getMod() {
        return list.getSelected();
    }

    private void refresh() {
        ModEntry mod = getMod();
        var widgets = new ArrayList<BookWidget>();
        widgets.add(new Spacer(0));
        widgets.add(new ModIcon(32, mod.id(), mod.name()));
        if (!mod.version().isEmpty()) widgets.add(new TextLine(Component.literal(mod.version())).setStyle(TextStyle.MUTED));
        widgets.add(new Column(0).setScrolling().add(new Paragraph(Component.literal(mod.description())).setAlign(Align.CENTER)));
        if (mod.hasChapter()) widgets.add(new TextButton(Component.translatable("bookbinder.settings.open"), ButtonStyle.PRIMARY, () -> open.accept(getMod())).setWidth(Length.fixed(86)));
        about.setWidgets(widgets);
    }

    /** Without anything to say there is no note. */
    private static boolean isExplained(ModEntry mod) {
        return mod.id().equals(ModEntry.OWN) || !mod.authors().isEmpty() || !mod.license().isEmpty();
    }

    @Override public BookPage getLeft() { return left; }
    @Override public BookPage getRight() { return right; }
    @Override public List<Sheet> getSheets() { return !isExplained(getMod()) ? List.of() : mods.stream().filter(ContentsPages::isExplained).map(it -> new Sheet(this, it, null, null)).toList(); }
    @Override public Sheet getSelected() { return new Sheet(this, getMod(), null, null); }
    @Override public int getPosition(Sheet sheet) { return mods.indexOf(sheet.mod()); }

    @Override
    public Component getTitle(Sheet sheet) {
        return Component.translatable(sheet.mod().id().equals(ModEntry.OWN) ? "bookbinder.settings.hint" : "bookbinder.settings.about");
    }

    @Override
    public BookWidget createContent(Sheet sheet) {
        ModEntry mod = sheet.mod();
        var lines = new Column(6).setScrolling();
        if (mod.id().equals(ModEntry.OWN)) return lines.add(new Paragraph(Component.translatable("bookbinder.settings.hint.all")));
        if (!mod.authors().isEmpty()) lines.add(new Paragraph(Component.translatable("bookbinder.settings.authors", mod.authors())));
        if (!mod.license().isEmpty()) lines.add(new Paragraph(Component.translatable("bookbinder.settings.license", mod.license())).setStyle(TextStyle.MUTED));
        return lines;
    }
}
