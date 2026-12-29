package me.tinyoverflow.bookbinder.api.settings;

import java.net.URI;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Predicate;
import me.tinyoverflow.bookbinder.api.Area;
import me.tinyoverflow.bookbinder.api.BookIcon;
import me.tinyoverflow.bookbinder.api.BookPage;
import me.tinyoverflow.bookbinder.api.ButtonStyle;
import me.tinyoverflow.bookbinder.api.Pen;
import me.tinyoverflow.bookbinder.api.SearchQuery;
import me.tinyoverflow.bookbinder.api.widget.Align;
import me.tinyoverflow.bookbinder.api.widget.BookWidget;
import me.tinyoverflow.bookbinder.api.widget.Column;
import me.tinyoverflow.bookbinder.api.widget.EntryView;
import me.tinyoverflow.bookbinder.api.widget.IconButton;
import me.tinyoverflow.bookbinder.api.widget.Length;
import me.tinyoverflow.bookbinder.api.widget.Paragraph;
import me.tinyoverflow.bookbinder.api.widget.Row;
import me.tinyoverflow.bookbinder.api.widget.SearchField;
import me.tinyoverflow.bookbinder.api.widget.SwitchRow;
import me.tinyoverflow.bookbinder.api.widget.TextButton;
import me.tinyoverflow.bookbinder.api.widget.TextLine;
import me.tinyoverflow.bookbinder.api.widget.TextStyle;
import me.tinyoverflow.bookbinder.internal.ForeignSettings;
import me.tinyoverflow.bookbinder.internal.ModIcon;
import me.tinyoverflow.bookbinder.internal.ModLink;
import me.tinyoverflow.bookbinder.internal.Updates;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.network.chat.Component;

/** The table of contents: the mods at the left, and more about the chosen one at the right. */
final class ContentsPages implements Pages {
    private final Consumer<ModEntry> open;
    private final Predicate<ModEntry> openForeign;
    private final Consumer<URI> openLink;
    /** Whether mods without a chapter are there too. */
    private final boolean all;
    private final List<ModEntry> mods;
    private final EntryView<ModEntry> list;
    private final BookPage left;
    private final Column about = new Column(6).setAlign(Align.CENTER);
    private final BookPage right = BookPage.right(() -> Component.literal(getMod() == null ? "" : getMod().name()), about);
    private final Set<ModEntry> failed = new HashSet<>();
    private SearchQuery query = SearchQuery.EMPTY;
    private List<ModEntry> found = List.of();
    private boolean libraries;

    /** @param openForeign opens the settings of a mod without a chapter, false if that fails */
    ContentsPages(boolean all, Consumer<ModEntry> open, Predicate<ModEntry> openForeign, Consumer<URI> openLink) {
        this.openLink = openLink;
        this.all = all;
        this.open = open;
        this.openForeign = openForeign;
        mods = ModEntry.list(all);
        list = new EntryView<ModEntry>(1, this::createEntry, it -> refresh())
            .setGap(2).setPadding(3).setDoubleClick(it -> { if (it.hasChapter()) open.accept(it); });
        var column = new Column(4);
        if (all) {
            column.add(new SearchField(Component.translatable("bookbinder.settings.search_mods"), this::search));
            list.setGroups(ModEntry::hasChapter, it -> new TextLine(Component.translatable(it.hasChapter() ? "bookbinder.settings.with_chapter" : "bookbinder.settings.others")).setStyle(TextStyle.MUTED).setHeight(Length.fixed(13)));
        }
        column.add(list);
        if (all) column.add(new SwitchRow(Component.translatable("bookbinder.settings.libraries"), () -> libraries, value -> {
            libraries = value;
            fill();
        }));
        left = BookPage.left(Component.translatable("bookbinder.settings.contents"), column);
        fill();
    }

    private BookWidget createEntry(ModEntry mod) {
        return new Row(6)
            .add(new ModIcon(16, mod.id(), mod.name()))
            .add(new TextLine(Component.literal(mod.name())).setQuery(() -> query).setWidth(Length.FILL))
            .add(new UpdateMark(mod.id()));
    }

    void show(ModEntry mod) {
        if (!found.contains(mod)) return;
        list.setSelected(mod);
        refresh();
    }

    /** An arrow behind a mod with a newer version. */
    private static final class UpdateMark extends BookWidget {
        private final String mod;

        private UpdateMark(String mod) {
            super(new Area(0, 0, BookIcon.ASCENDING.getWidth(), BookIcon.ASCENDING.getHeight()));
            this.mod = mod;
            setVisible(() -> Updates.of(mod) != null);
        }

        @Override
        public void draw(Pen pen, float delta) {
            pen.icon(BookIcon.ASCENDING, getArea().x(), getArea().y() + (getArea().h() - BookIcon.ASCENDING.getHeight()) / 2, pen.getSkin().getYes());
            if (pen.hovers(getArea())) pen.setTooltip(List.of(Component.translatable("bookbinder.update.version", Updates.of(mod).version())));
        }
    }

    private void search(SearchQuery query) {
        this.query = query;
        fill();
    }

    private void fill() {
        ModEntry before = getMod();
        found = mods.stream().filter(it -> libraries || !it.isLibrary()).filter(it -> query.matches(it.name(), it.id(), it.description())).toList();
        list.setEntries(found);
        // Whoever types a name wants that mod, and not one that only mentions it.
        ModEntry named = query.isEmpty() ? null : found.stream().filter(it -> query.matches(it.name())).findFirst().orElse(null);
        list.setSelected(named != null ? named : found.contains(before) ? before : found.isEmpty() ? null : found.getFirst());
        refresh();
    }

    /** Null if nothing was found. */
    private ModEntry getMod() {
        return list.getSelected();
    }

    private void refresh() {
        ModEntry mod = getMod();
        var widgets = new ArrayList<BookWidget>();
        if (mod != null) {
            widgets.add(createHead(mod));
            var update = Updates.of(mod.id());
            if (update != null) widgets.add(createUpdate(update));
            widgets.add(new Column(0).setScrolling().add(new Paragraph(Component.literal(mod.description())).setQuery(() -> query)));
            // Two next to each other.
            var links = ModLink.of(mod.id());
            var rows = new Column(4);
            for (int i = 0; i < links.size(); i += 2) {
                var row = new Row(4).add(createLink(links.get(i)));
                if (i + 1 < links.size()) row.add(createLink(links.get(i + 1)));
                rows.add(row);
            }
            if (!links.isEmpty()) widgets.add(rows);
            if (mod.hasChapter()) {
                widgets.add(createButton("bookbinder.settings.open", () -> open.accept(mod)));
            } else if (failed.contains(mod)) {
                widgets.add(createHint("bookbinder.settings.foreign.broken"));
            } else if (ForeignSettings.has(mod.id())) {
                widgets.add(createButton("bookbinder.settings.open", () -> {
                    if (openForeign.test(mod)) return;
                    failed.add(mod);
                    refresh();
                }));
            } else if (ForeignSettings.needsModMenu(mod.id())) {
                widgets.add(createHint("bookbinder.settings.foreign.mod_menu"));
            }
        }
        about.setWidgets(widgets);
    }

    private static BookWidget createHead(ModEntry mod) {
        var lines = new Column(4);
        if (mod.id().equals(ModEntry.OWN)) {
            // Its name is the one of the chapter, not of the library.
            var library = FabricLoader.getInstance().getModContainer(ModEntry.OWN).orElseThrow().getMetadata();
            lines.add(new TextLine(Component.literal(library.getName()))).add(new TextLine(Component.translatable("bookbinder.settings.version", library.getVersion().getFriendlyString())).setStyle(TextStyle.MUTED));
        } else if (!mod.version().isEmpty()) {
            lines.add(new TextLine(Component.translatable("bookbinder.settings.version", mod.version())));
        }
        if (!mod.authors().isEmpty()) lines.add(new TextLine(Component.translatable("bookbinder.settings.authors", mod.authors())).setStyle(TextStyle.MUTED));
        return new Row(8).add(new ModIcon(32, mod.id(), mod.name())).add(lines);
    }

    private BookWidget createUpdate(Updates.Update update) {
        var row = new Row(4).add(new UpdateMark(update.modId())).add(new TextLine(Component.translatable("bookbinder.update.version", update.version())).setWidth(Length.FILL));
        if (update.modrinth() != null) row.add(createDownload(ModLink.Kind.MODRINTH, update.modrinth()));
        return row.add(createDownload(ModLink.Kind.GITHUB, update.github()));
    }

    private BookWidget createDownload(ModLink.Kind kind, URI address) {
        return new IconButton(kind.getIcon(), Component.translatable("bookbinder.update.open", Component.translatable(kind.getKey())), () -> openLink.accept(address)).setActive(() -> true);
    }

    private BookWidget createLink(ModLink link) {
        return new TextButton(Component.translatable(link.kind().getKey()), ButtonStyle.NORMAL, () -> openLink.accept(link.address())).setIcon(link.kind().getIcon()).setWidth(Length.FILL);
    }

    private static BookWidget createButton(String text, Runnable action) {
        return new TextButton(Component.translatable(text), ButtonStyle.PRIMARY, action).setWidth(Length.FILL);
    }

    private static BookWidget createHint(String text) {
        return new Paragraph(Component.translatable(text)).setAlign(Align.CENTER).setStyle(TextStyle.MUTED);
    }

    boolean isAll() { return all; }

    /** Without anything to say there is no note. */
    private static boolean isExplained(ModEntry mod) {
        return mod.id().equals(ModEntry.OWN) || !mod.authors().isEmpty() || !mod.license().isEmpty();
    }

    @Override public BookPage getLeft() { return left; }
    @Override public BookPage getRight() { return right; }

    @Override
    public List<Sheet> getSheets() {
        if (getMod() == null || !isExplained(getMod())) return List.of();
        return found.stream().filter(ContentsPages::isExplained).map(it -> new Sheet(this, it, null, null)).toList();
    }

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
