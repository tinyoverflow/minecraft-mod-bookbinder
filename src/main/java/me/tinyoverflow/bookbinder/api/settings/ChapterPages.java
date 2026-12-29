package me.tinyoverflow.bookbinder.api.settings;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import me.tinyoverflow.bookbinder.api.Area;
import me.tinyoverflow.bookbinder.api.BookIcon;
import me.tinyoverflow.bookbinder.api.BookPage;
import me.tinyoverflow.bookbinder.api.BookbinderScreen;
import me.tinyoverflow.bookbinder.api.ButtonStyle;
import me.tinyoverflow.bookbinder.api.Pen;
import me.tinyoverflow.bookbinder.api.SearchQuery;
import me.tinyoverflow.bookbinder.api.widget.TextStyle;
import me.tinyoverflow.bookbinder.internal.Updates;
import me.tinyoverflow.bookbinder.api.widget.BookWidget;
import me.tinyoverflow.bookbinder.api.widget.Column;
import me.tinyoverflow.bookbinder.api.widget.EmptyHint;
import me.tinyoverflow.bookbinder.api.widget.EntryView;
import me.tinyoverflow.bookbinder.api.widget.IconButton;
import me.tinyoverflow.bookbinder.api.widget.Length;
import me.tinyoverflow.bookbinder.api.widget.Paragraph;
import me.tinyoverflow.bookbinder.api.widget.Picture;
import me.tinyoverflow.bookbinder.api.widget.SearchField;
import me.tinyoverflow.bookbinder.api.widget.SettingRow;
import me.tinyoverflow.bookbinder.api.widget.TextButton;
import me.tinyoverflow.bookbinder.api.widget.TextLine;
import net.minecraft.network.chat.Component;

/** The open chapter of a mod: search and categories at the left, and the settings of the chosen category at the right. */
final class ChapterPages implements Pages {
    private static final int CENTER = 101;

    private final ModEntry mod;
    private final SettingsChapter chapter;
    private final List<BookWidget> leftWidgets = new ArrayList<>();
    private final EntryView<SettingsCategory> list;
    /** Null if this book has no table of contents. */
    private final TextButton all;
    /** Leads to the download, null if there is nothing newer. */
    private final TextButton update;
    private final Map<SettingsCategory, BookPage> pages = new HashMap<>();
    private final Map<SettingsCategory, Column> columns = new HashMap<>();
    private final Map<Setting<?>, Setting.Row<?>> rows = new HashMap<>();
    private SearchQuery query = SearchQuery.EMPTY;
    private List<ChapterSearch.Found> found = List.of();
    private SettingsCategory category;
    private Setting<?> selected;

    /**
     * @param back what the arrow does, and where it leads
     * @param contents opens the table of contents, null if the arrow leads there
     */
    ChapterPages(ModEntry mod, SettingsChapter chapter, Runnable back, Runnable contents) {
        this.mod = mod;
        this.chapter = chapter;
        leftWidgets.add(new IconButton(14, 8, BookIcon.PREVIOUS, Component.translatable(contents == null ? "bookbinder.settings.contents" : "bookbinder.settings.back"), back));
        leftWidgets.add(new SearchField(new Area(14, 29, 176, IconButton.SIZE), Component.translatable("bookbinder.settings.search"), this::search));
        list = new EntryView<SettingsCategory>(new Area(14, 51, 176, 100), this::look, this::choose).setGap(2).setEntryHeight(17);
        if (chapter.getCategories().stream().anyMatch(it -> it.getGroup() != null)) {
            list.setGroups(it -> it.getGroup() == null ? null : it.getGroup().getString(), it -> new TextLine(it.getGroup()).setStyle(TextStyle.MUTED).setHeight(Length.fixed(13)));
        }
        leftWidgets.add(list);
        all = contents == null ? null : new TextButton(Component.translatable("bookbinder.settings.all"), ButtonStyle.NORMAL, contents);
        if (all != null) leftWidgets.add(all);
        var newer = contents == null ? null : Updates.of(mod.id());
        update = newer == null ? null : new TextButton(Component.translatable("bookbinder.update.version", newer.version()), ButtonStyle.NORMAL, contents);
        if (update != null) leftWidgets.add(update);
        place();
        search(SearchQuery.EMPTY);
    }

    /** The book can become higher or lower at any time. */
    private void place() {
        int bottom = BookbinderScreen.getBookHeight() - 16;
        if (all != null) all.setArea(new Area(14, bottom - 17, 176, 17));
        if (update != null) update.setArea(new Area(14, bottom - 38, 176, 17));
        var area = new Area(14, 51, 176, bottom - 51 - (all == null ? 0 : 22) - (update == null ? 0 : 21));
        if (!area.equals(list.getArea())) list.setArea(area);
    }

    private EntryView.Entry look(SettingsCategory category) {
        var entry = EntryView.Entry.of(category.getTitle());
        int hits = hits(category).size();
        return query.isEmpty() || hits == 0 ? entry : entry.withNumber(String.valueOf(hits));
    }

    private List<Setting<?>> hits(SettingsCategory category) {
        return found.stream().filter(it -> it.category() == category).findFirst().map(ChapterSearch.Found::settings).orElse(List.of());
    }

    private void search(SearchQuery query) {
        this.query = query;
        found = ChapterSearch.find(chapter, query);
        var categories = found.stream().map(ChapterSearch.Found::category).toList();
        list.setEntries(categories);
        list.setQuery(query);
        rows.values().forEach(it -> mark(it.widget()));
        columns.forEach((it, column) -> column.setWidgets(rowsOf(it)));
        if (!categories.isEmpty() && !categories.contains(category)) show(categories.getFirst());
        list.setSelected(category);
        List<Setting<?>> hits = category == null ? List.of() : hits(category);
        if (query.isEmpty() || selected == null || !hits.contains(selected)) selected = query.isEmpty() || hits.isEmpty() ? null : hits.getFirst();
    }

    private void choose(SettingsCategory category) {
        if (category != this.category) show(category);
    }

    private void show(SettingsCategory category) {
        this.category = category;
        List<Setting<?>> hits = hits(category);
        selected = query.isEmpty() || hits.isEmpty() ? null : hits.getFirst();
        pages.computeIfAbsent(category, this::createPage);
    }

    private BookPage createPage(SettingsCategory category) {
        Component reason = category.getUnavailable();
        if (reason != null) return BookPage.right(category.getTitle(), new EmptyHint(Component.translatable("bookbinder.settings.unavailable"), reason));
        if (category.hasPage()) return category.createPage();
        var column = new Column(4).setScrolling();
        columns.put(category, column);
        column.setWidgets(rowsOf(category));
        return BookPage.right(category.getTitle(), column);
    }

    private List<BookWidget> rowsOf(SettingsCategory category) {
        return hits(category).stream().<BookWidget>map(it -> row(it).widget()).toList();
    }

    private Setting.Row<?> row(Setting<?> setting) {
        var row = rows.get(setting);
        if (row != null) return row;
        row = setting.createRow();
        if (row.widget() instanceof SettingRow it) it.setHighlighted(() -> selected == setting);
        mark(row.widget());
        rows.put(setting, row);
        return row;
    }

    private void mark(BookWidget row) {
        if (row instanceof SettingRow it) it.setQuery(query);
    }

    /** One setting can show or hide others. */
    private void refresh() {
        var now = ChapterSearch.find(chapter, query);
        if (now.equals(found)) return;
        Setting<?> before = selected;
        search(query);
        if (before != null && hits(category).contains(before)) selected = before;
    }

    /** The setting below the mouse stays chosen until it is another one. */
    private void follow(Pen pen) {
        if (!pen.hovers(new Area(206, 32, 176, BookbinderScreen.getBookHeight() - 48)) || !columns.containsKey(category)) return;
        for (Setting<?> setting : hits(category)) if (pen.hovers(row(setting).widget().getArea())) selected = setting;
    }

    private final BookPage left = new BookPage() {
        @Override
        public void draw(Pen pen, float delta) {
            refresh();
            pen.heading(mod.name(), CENTER);
        }

        @Override
        public List<BookWidget> widgets() {
            place();
            return leftWidgets;
        }
    };

    private final BookPage empty = BookPage.right(new EmptyHint(Component.translatable("bookbinder.settings.none"), Component.empty()));

    @Override public BookPage getLeft() { return left; }

    @Override
    public BookPage getRight() {
        if (chapter.getCategories().isEmpty()) return empty;
        if (found.isEmpty()) return BookPage.EMPTY;
        BookPage page = pages.get(category);
        return !columns.containsKey(category) ? page : new Following(page, this::follow);
    }

    private record Following(BookPage page, Consumer<Pen> follow) implements BookPage {
        @Override
        public void draw(Pen pen, float delta) {
            follow.accept(pen);
            page.draw(pen, delta);
        }

        @Override
        public List<BookWidget> widgets() {
            return page.widgets();
        }
    }

    /** With a search only what was found, otherwise the category itself is the first sheet. */
    @Override
    public List<Sheet> getSheets() {
        if (found.isEmpty() || category == null) return List.of();
        var sheets = new ArrayList<Sheet>();
        List<Setting<?>> hits = columns.containsKey(category) ? hits(category) : List.of();
        if (query.isEmpty() || hits.isEmpty()) sheets.add(new Sheet(this, null, category, null));
        for (Setting<?> setting : hits) sheets.add(new Sheet(this, null, category, setting));
        return sheets;
    }

    @Override
    public Sheet getSelected() {
        return selected == null ? null : new Sheet(this, null, category, selected);
    }

    @Override
    public int getPosition(Sheet sheet) {
        return 1000 * (1 + chapter.getCategories().indexOf(sheet.category())) + sheet.category().getSettings().indexOf(sheet.setting()) + 1;
    }

    @Override
    public Component getTitle(Sheet sheet) {
        return sheet.setting() == null ? sheet.category().getTitle() : sheet.setting().getTitle();
    }

    @Override
    public SearchQuery getQuery() {
        return query;
    }

    @Override
    public BookWidget createContent(Sheet sheet) {
        var lines = new Column(6).setScrolling();
        if (sheet.setting() != null) {
            explain(lines, row(sheet.setting()));
        } else {
            BookWidget preview = sheet.category().createPreview();
            if (preview != null) lines.add(preview);
            if (sheet.category().getDescription() != null) lines.add(new Paragraph(sheet.category().getDescription()).setQuery(this::getQuery));
        }
        return lines;
    }

    private <T> void explain(Column lines, Setting.Row<T> row) {
        Setting<T> setting = row.setting();
        BookWidget preview = setting.createPreview(row::shown);
        if (preview != null) lines.add(preview);
        if (setting.hasPicture()) lines.add(new ValuePicture<>(row).setWidth(Length.FILL));
        // A value can have an explanation while another one has none.
        lines.add(new Paragraph(() -> orEmpty(setting.describe(row.shown()))).setQuery(this::getQuery).setVisible(() -> setting.describe(row.shown()) != null));
        Component usual = setting.nameDefault();
        if (usual != null) lines.add(new Paragraph(Component.translatable("bookbinder.settings.default", usual)).setStyle(TextStyle.MUTED));
    }

    private static Component orEmpty(Component text) {
        return text == null ? Component.empty() : text;
    }

    /** The picture of the current value. */
    private static final class ValuePicture<T> extends BookWidget {
        private final Setting.Row<T> row;
        private final Map<T, Picture> pictures = new HashMap<>();

        private ValuePicture(Setting.Row<T> row) {
            super(new Area(0, 0, 0, 0));
            this.row = row;
        }

        /** Can be null. */
        private Picture current() {
            T value = row.shown();
            if (!pictures.containsKey(value)) pictures.put(value, row.setting().createPicture(value));
            return pictures.get(value);
        }

        @Override
        public int getContentHeight(int width) {
            Picture picture = current();
            return picture == null ? 0 : picture.getContentHeight(width);
        }

        @Override
        public void draw(Pen pen, float delta) {
            Picture picture = current();
            if (picture == null) return;
            picture.setArea(getArea());
            picture.draw(pen, delta);
        }
    }
}
