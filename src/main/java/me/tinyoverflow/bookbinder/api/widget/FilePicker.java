package me.tinyoverflow.bookbinder.api.widget;

import java.nio.file.Files;
import java.nio.file.Path;
import java.text.Collator;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import java.util.function.IntFunction;
import java.util.function.Supplier;
import me.tinyoverflow.bookbinder.api.Area;
import me.tinyoverflow.bookbinder.api.BookIcon;
import me.tinyoverflow.bookbinder.api.ButtonStyle;
import me.tinyoverflow.bookbinder.api.Pen;
import me.tinyoverflow.bookbinder.api.SearchQuery;
import me.tinyoverflow.bookbinder.api.TextLayout;
import me.tinyoverflow.bookbinder.internal.BookLayout;
import me.tinyoverflow.bookbinder.internal.files.Folders;
import me.tinyoverflow.bookbinder.internal.files.Folders.File;
import me.tinyoverflow.bookbinder.internal.files.Places;
import me.tinyoverflow.bookbinder.internal.files.Places.Place;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;

/**
 * A large note above the book where the player chooses files of their computer. It has the usual folders, a search, and space for a preview of your own.
 * Give {@link #getOverlay} to an {@link IconButton}, or return it from {@link BookWidget#getOverlay} and call {@link #open}.
 *
 * <p>Some launchers may not show all folders to the game. With {@link #setSystem} the player can still go to the window of their system,
 * see {@link me.tinyoverflow.bookbinder.api.FileChooser}.
 */
public final class FilePicker {
    private static final int MARGIN = 8;
    private static final int PADDING = 10;
    private static final int GAP = 10;
    private static final int TREE = 108;
    private static final int PREVIEW = 108;
    private static final int ROW = 24;
    private static final int TICK = 9;
    /** Milliseconds between two looks into the folder, because files can appear while it is open. */
    private static final long INTERVAL = 2000;
    /** The second click of a double click on a folder would already hit what is inside. */
    private static final long PAUSE = 300;

    /** A folder below one of the places. The same folder can be in more than one of them. */
    private record Node(Place place, Path path) {}

    private record Start(List<Place> places, Path folder) {}

    private final Consumer<List<Path>> chosen;
    private final Popover note;
    private final TreeView<Node> tree = new TreeView<>(this::look, this::childrenOf, it -> go(it.place, it.path));
    private final EntryView<File> list = new EntryView<File>(1, FileRow::new, this::click).setPadding(0).setEntryHeight(ROW);
    private final SearchField search;
    private final Row columns = new Row(GAP);
    private final TextButton system;
    private final TextLine missing;
    private final Folders folders = new Folders(Util.ioPool());

    private List<String> endings = List.of();
    private boolean many;
    private IntFunction<Component> confirm = it -> it > 1 ? Component.translatable("bookbinder.files.choose.many", it) : Component.translatable("bookbinder.files.choose");
    private Supplier<Path> first = () -> null;
    private Consumer<Path> visited = it -> {};
    private Runnable outside;

    private CompletableFuture<Start> starting;
    private List<Place> places = List.of();
    private Place place;
    private Path folder;
    private final Set<Node> open = new HashSet<>();
    private Path shown;
    private final Set<Path> ticked = new HashSet<>();
    private SearchQuery query = SearchQuery.EMPTY;
    private SortOrder order = new SortOrder(1, true);
    private long looked;
    private long went;

    /** @param chosen called with at least one file after the player has confirmed */
    public FilePicker(Component title, Consumer<List<Path>> chosen) {
        this.chosen = Objects.requireNonNull(chosen, "chosen");
        search = new SearchField(text("search"), it -> {
            query = it;
            fill();
        });
        search.setSorting(List.of(SortField.of(text("name")), SortField.of(text("date")).withDescendingFirst()), () -> order, it -> {
            order = it;
            fill();
        });
        search.setEnter(this::confirm);
        search.setWidth(Length.fixed(150));
        tree.setOpen(open);
        tree.setWidth(Length.fixed(TREE));
        tree.setHint(() -> text("reading"), Component::empty);
        list.setHint(this::noneTitle, this::noneText);
        list.setDoubleClick(it -> {
            if (!it.folder()) choose(List.of(it.path()));
        });
        columns.add(tree).add(list).setHeight(Length.FILL);
        missing = new TextLine(text("missing")).setStyle(TextStyle.MUTED);
        missing.setVisible(() -> outside != null);
        system = new TextButton(text("system"), ButtonStyle.NORMAL, () -> {
            close();
            outside.run();
        }).setIcon(BookIcon.OPEN);
        system.setVisible(() -> outside != null);
        note = new Popover(new Content(new Column(6)
            .add(new TextLine(title).setStyle(TextStyle.HEADING).setAlign(Align.CENTER).setWidth(Length.FILL))
            .add(new Row(5).add(new IconButton(BookIcon.UP, text("up"), this::goUp).setEnabled(() -> folder != null && folder.getParent() != null)).add(new PathLine()).add(search))
            .add(columns)
            .add(new Row(5).add(missing).add(system).add(new Spacer())
                .add(new TextButton(Component.translatable("gui.cancel"), ButtonStyle.NORMAL, this::close))
                .add(new TextButton(() -> confirm.apply(Math.max(1, getChosen().size())), ButtonStyle.PRIMARY, this::confirm).setEnabled(() -> !getChosen().isEmpty())))))
            .setCentered().setPadding(PADDING).setPrepare(this::prepare)
            .setPlace(() -> new Area(MARGIN, MARGIN, BookLayout.WIDTH - 2 * MARGIN, BookLayout.height() - 2 * MARGIN));
    }

    private static Component text(String key) { return Component.translatable("bookbinder.files." + key); }

    /** Shows only files with one of these endings, with or without the dot. */
    public FilePicker setEndings(List<String> endings) {
        this.endings = endings.stream().map(it -> (it.startsWith(".") ? it : "." + it).toLowerCase(Locale.ROOT)).toList();
        return this;
    }

    /** The player can choose more than one file. */
    public FilePicker setMany() {
        many = true;
        return this;
    }

    /** The button at the end, with the number of files that it takes. */
    public FilePicker setConfirm(IntFunction<Component> label) {
        confirm = label;
        return this;
    }

    /**
     * Remembers the folder.
     *
     * @param first asked whenever it opens. With null, or if it is gone, it starts with the downloads
     * @param visited called with every folder the player goes to
     */
    public FilePicker setFolder(Supplier<Path> first, Consumer<Path> visited) {
        this.first = first;
        this.visited = visited;
        return this;
    }

    /** At the right, next to the files. Ask {@link #getShown} what it has to show. */
    public FilePicker setPreview(BookWidget preview) {
        columns.add(preview.setWidth(Length.fixed(PREVIEW)).setHeight(Length.FILL));
        return this;
    }

    /** Adds a button that leads to the window of the system. The note is closed already when it is called. */
    public FilePicker setSystem(Runnable system) {
        outside = system;
        return this;
    }

    public BookOverlay getOverlay() { return note; }
    public void open() { note.open(); }
    public void close() { note.close(); }

    /** The file the player has clicked last, null without one. */
    public Path getShown() { return shown; }
    /** Null as long as it is still looking for the first one. */
    public Path getFolder() { return folder; }
    /** What the button at the end would take. */
    public List<Path> getChosen() {
        if (ticked.isEmpty()) return shown == null ? List.of() : List.of(shown);
        return list(it -> ticked.contains(it.path()), SearchQuery.EMPTY).stream().map(File::path).toList();
    }

    private void confirm() { choose(getChosen()); }

    private void choose(List<Path> files) {
        if (files.isEmpty()) return;
        close();
        chosen.accept(files);
    }

    private void prepare() {
        search.setText("");
        ticked.clear();
        shown = null;
        Path wanted = folder != null ? folder : first.get();
        starting = CompletableFuture.supplyAsync(() -> {
            var places = Places.find();
            Path start = wanted == null ? null : wanted.toAbsolutePath().normalize();
            return new Start(places, start != null && Files.isDirectory(start) ? start : places.isEmpty() ? null : places.getFirst().path());
        }, Util.ioPool());
    }

    private void go(Place in, Path path) {
        place = in;
        if (!path.equals(folder)) {
            folder = path;
            shown = null;
            ticked.clear();
            search.setText("");
            list.getScroll().reset();
            visited.accept(path);
        }
        went = Util.getMillis();
        lookAgain();
        tree.refresh();
        fill();
    }

    /** Also opens everything around it in the tree. */
    private void go(Path path) {
        Place around = place != null && path.startsWith(place.path()) ? place : Places.around(places, path);
        if (around != null && !path.equals(around.path())) for (Path it = path.getParent(); it != null && it.startsWith(around.path()); it = it.getParent()) open.add(new Node(around, it));
        go(around, path);
        if (around != null) tree.reveal(new Node(around, path));
    }

    private void goUp() { go(folder.getParent()); }

    private void lookAgain() {
        looked = Util.getMillis();
        folders.look(folder);
    }

    private void update() {
        if (starting != null && starting.isDone()) {
            var start = starting.join();
            starting = null;
            places = start.places;
            place = null;
            tree.setRoots(places.stream().map(it -> new Node(it, it.path())).toList());
            if (start.folder != null) go(start.folder);
        }
        if (folder == null) return;
        if (Util.getMillis() - looked > INTERVAL) lookAgain();
        if (folders.update()) {
            tree.refresh();
            fill();
        }
        tree.setSelected(place == null ? null : new Node(place, folder));
        list.setSelected(list.getEntries().stream().filter(it -> it.path().equals(shown)).findFirst().orElse(null));
    }

    private static Collator names() { return Collator.getInstance(locale()); }
    private static Locale locale() { return Locale.forLanguageTag(Minecraft.getInstance().getLanguageManager().getSelected().replace('_', '-')); }

    private TreeView.Node look(Node node) {
        boolean root = node.path.equals(node.place.path());
        Path name = node.path.getFileName();
        var title = root && node.place.key() != null ? text(node.place.key()) : Component.literal(name == null ? node.path.toString() : name.toString());
        return TreeView.Node.of(title).withIcon(root ? node.place.icon() : BookIcon.FOLDER).asBranch();
    }

    /** Only looks into those that are open, otherwise it would go through the whole computer. */
    private Collection<Node> childrenOf(Node node) {
        if (!open.contains(node)) return List.of();
        var inside = folders.get(node.path);
        if (inside == null) return List.of();
        return inside.files().stream().filter(it -> it.folder() && (!it.hidden() || folder != null && folder.startsWith(it.path())))
            .sorted(Comparator.comparing(File::name, names())).map(it -> new Node(node.place, it.path())).toList();
    }

    private boolean fits(File file) {
        String name = file.name().toLowerCase(Locale.ROOT);
        return !file.hidden() && (file.folder() || endings.isEmpty() || endings.stream().anyMatch(name::endsWith));
    }

    /** Folders come first. */
    private List<File> list(java.util.function.Predicate<File> filter, SearchQuery query) {
        var inside = folder == null ? null : folders.get(folder);
        if (inside == null) return List.of();
        var byName = Comparator.comparing(File::name, names());
        var field = order.field() == 0 ? byName : Comparator.comparingLong(File::modified);
        var files = new ArrayList<File>();
        inside.files().stream().filter(it -> it.folder() && fits(it) && filter.test(it) && query.matches(it.name())).sorted(byName).forEach(files::add);
        inside.files().stream().filter(it -> !it.folder() && fits(it) && filter.test(it) && query.matches(it.name())).sorted(order.descending() ? field.reversed() : field).forEach(files::add);
        return files;
    }

    private void fill() {
        list.setEntries(list(it -> true, query));
        var inside = folder == null ? null : folders.get(folder);
        if (inside == null) return;
        // They can disappear at any time.
        var there = new HashSet<Path>();
        for (File it : inside.files()) there.add(it.path());
        ticked.retainAll(there);
        if (shown != null && !there.contains(shown)) shown = null;
    }

    private Component noneTitle() {
        var inside = folder == null ? null : folders.get(folder);
        if (inside == null) return text("reading");
        return !inside.readable() ? text("unreadable") : query.isEmpty() ? text("none") : Component.translatable("bookbinder.search.none");
    }

    private Component noneText() {
        var inside = folder == null ? null : folders.get(folder);
        if (inside == null) return Component.empty();
        return !inside.readable() ? text("unreadable.text") : query.isEmpty() ? text("none.text") : Component.translatable("bookbinder.search.other");
    }

    private void click(File file) {
        if (Util.getMillis() - went < PAUSE) return;
        if (file.folder()) go(file.path());
        else shown = file.path();
    }

    private void tick(File file) {
        if (!ticked.remove(file.path())) ticked.add(file.path());
        shown = file.path();
    }

    /** Keeps everything up to date while it is open. */
    private final class Content extends Composite {
        private Content(BookWidget content) {
            setContent(content);
        }

        @Override
        public void draw(Pen pen, float delta) {
            update();
            super.draw(pen, delta);
        }
    }

    /** Where the player is. The end matters most, so the beginning is left out if it is too long. */
    private final class PathLine extends BookWidget {
        private PathLine() {
            super(new Area(0, 0, 0, IconButton.SIZE));
            setWidth(Length.FILL);
        }

        private String name() {
            if (place == null) return folder.toString();
            var name = new StringBuilder(look(new Node(place, place.path())).getTitle().getString());
            if (!folder.equals(place.path())) for (Path it : place.path().relativize(folder)) name.append(" / ").append(it);
            return name.toString();
        }

        @Override
        public void draw(Pen pen, float delta) {
            if (folder == null) return;
            String text = name();
            while (pen.measure(text) > getArea().w()) {
                int next = text.indexOf(" / ", 2);
                if (next < 0) {
                    text = TextLayout.fit(text, getArea().w(), pen::measure);
                    break;
                }
                text = "…" + text.substring(next);
            }
            pen.text(text, getArea().x(), getArea().y() + getArea().h() / 2 - 4, pen.getColors().text());
            if (pen.hovers(getArea())) pen.setTooltip(List.of(Component.literal(folder.toString())));
        }
    }

    private final class FileRow extends BookWidget {
        private final File file;

        private FileRow(File file) {
            super(new Area(0, 0, 0, 0));
            this.file = file;
        }

        private boolean canBeTicked() { return many && !file.folder(); }

        private Area getTick() { return new Area(getArea().x() + 4, getArea().y() + (getArea().h() - TICK) / 2, TICK, TICK); }

        @Override
        public void draw(Pen pen, float delta) {
            Area area = getArea();
            var colors = pen.getColors();
            var g = pen.getGraphics();
            int x = area.x() + 4;
            if (canBeTicked()) {
                Area box = getTick();
                int color = pen.hovers(tickArea()) ? colors.text() : colors.muted();
                g.fill(box.x(), box.y(), box.x() + TICK, box.y() + 1, color);
                g.fill(box.x(), box.y() + TICK - 1, box.x() + TICK, box.y() + TICK, color);
                g.fill(box.x(), box.y() + 1, box.x() + 1, box.y() + TICK - 1, color);
                g.fill(box.x() + TICK - 1, box.y() + 1, box.x() + TICK, box.y() + TICK - 1, color);
                if (ticked.contains(file.path())) pen.icon(BookIcon.CHECK, box.x() + 1, box.y() + 2, pen.getSkin().getYes());
            } else if (file.folder()) {
                pen.icon(BookIcon.FOLDER, x, area.y() + (area.h() - BookIcon.FOLDER.getHeight()) / 2, colors.number());
            }
            x += many || file.folder() ? TICK + 5 : 0;
            int room = area.x() + area.w() - 4 - x;
            int dot = file.folder() ? -1 : file.name().lastIndexOf('.');
            String name = dot > 0 ? file.name().substring(0, dot) : file.name();
            String fitted = TextLayout.fit(name, room, pen::measure);
            pen.marked(fitted, x, area.y() + (file.folder() ? area.h() / 2 - 4 : 4), colors.text(), colors.shadow(), query);
            if (!file.folder()) {
                String date = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale()).format(Instant.ofEpochMilli(file.modified()).atZone(ZoneId.systemDefault()));
                pen.text(TextLayout.fit((dot > 0 ? file.name().substring(dot) + ", " : "") + date, room, pen::measure), x, area.y() + 14, colors.muted());
            }
            if (!fitted.equals(name) && pen.hovers(area)) pen.setTooltip(List.of(Component.literal(file.name())));
        }

        /** Larger than the box, so it is easy to hit. */
        private Area tickArea() { return new Area(getArea().x(), getArea().y(), TICK + 8, getArea().h()); }

        @Override
        public boolean click(double x, double y, boolean doubleClick) {
            if (!canBeTicked() || !tickArea().contains(x, y) || Util.getMillis() - went < PAUSE) return false;
            tick(file);
            return true;
        }
    }
}
