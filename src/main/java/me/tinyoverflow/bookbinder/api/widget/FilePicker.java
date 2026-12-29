package me.tinyoverflow.bookbinder.api.widget;

import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.text.Collator;
import java.text.NumberFormat;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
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
import java.util.function.Predicate;
import java.util.function.Supplier;
import me.tinyoverflow.bookbinder.api.Area;
import me.tinyoverflow.bookbinder.api.BookIcon;
import me.tinyoverflow.bookbinder.api.BookToast;
import me.tinyoverflow.bookbinder.api.BookbinderScreen;
import me.tinyoverflow.bookbinder.api.ButtonStyle;
import me.tinyoverflow.bookbinder.api.FileChooser;
import me.tinyoverflow.bookbinder.api.Pen;
import me.tinyoverflow.bookbinder.api.SearchQuery;
import me.tinyoverflow.bookbinder.api.TextLayout;
import me.tinyoverflow.bookbinder.api.Toasts;
import me.tinyoverflow.bookbinder.api.widget.DataGrid.GridColumn;
import me.tinyoverflow.bookbinder.internal.BookLayout;
import me.tinyoverflow.bookbinder.internal.Config;
import me.tinyoverflow.bookbinder.internal.FieldBox;
import me.tinyoverflow.bookbinder.internal.PickerPlace;
import me.tinyoverflow.bookbinder.internal.files.Folders.File;
import me.tinyoverflow.bookbinder.internal.files.Folders;
import me.tinyoverflow.bookbinder.internal.files.Places.Place;
import me.tinyoverflow.bookbinder.internal.files.Places;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;

/**
 * A large note above the book where the player chooses files of their computer. It has the usual folders, a search, and space for a preview of your own.
 * Give it to an {@link IconButton}, or return {@link #getOverlay} from {@link BookWidget#getOverlay} and call {@link #open}.
 *
 * <p>Some launchers do not show all folders to the game. That is why the player can change to the window of their system, here and in the settings of
 * Bookbinder. It is the same for all mods. With {@link FileChooser} you can also open that window yourself.
 */
public final class FilePicker {
    /** Between the note and the edge of the screen. */
    private static final int MARGIN = 8;
    /** The note is wider than the book if there is space. */
    private static final int WIDEST = 640;
    private static final int HIGHEST = 380;
    private static final int PADDING = 10;
    private static final int GAP = 10;
    /** The tree and the preview. */
    private static final int NARROWEST_SIDE = 96;
    private static final int WIDEST_SIDE = 132;
    private static final int ROW = 16;
    /** From this width of the table on, a column has space. */
    private static final int DATE = 170;
    private static final int KIND = 235;
    private static final int SIZE = 290;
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
    private final DataGrid<File> list;
    private final SearchField search;
    private final Row columns = new Row(GAP);
    private final PathLine path = new PathLine();
    /** Null for all files. */
    private Component kind;
    private final Folders folders = new Folders(Util.ioPool());

    private List<String> endings = List.of();
    private boolean many;
    private IntFunction<Component> confirm = it -> it > 1 ? Component.translatable("bookbinder.files.choose.many", it) : Component.translatable("bookbinder.files.choose");
    private Supplier<Path> first = () -> null;
    private Consumer<Path> visited = it -> {};
    /** Null without one. */
    private BookWidget preview;

    private CompletableFuture<Start> starting;
    private List<Place> places = List.of();
    private Place place;
    private Path folder;
    private final Set<Node> open = new HashSet<>();
    private Path shown;
    private final Set<Path> ticked = new HashSet<>();
    private SearchQuery query = SearchQuery.EMPTY;
    /** A file to scroll to as soon as the folder is read. */
    private Path wanted;
    private long looked;
    private long went;

    /** @param chosen called with at least one file after the player has confirmed. The book can be closed by then if they have used the window of their system */
    public FilePicker(Component title, Consumer<List<Path>> chosen) {
        this.chosen = Objects.requireNonNull(chosen, "chosen");
        search = new SearchField(text("search"), it -> {
            query = it;
            fill();
        });
        search.setEnter(this::confirm);
        search.setWidth(Length.fixed(140));
        tree.setOpen(open);
        tree.setHint(() -> text("reading"), Component::empty);
        list = new DataGrid<>(List.of(
            GridColumn.<File>of(text("name"), NameCell::new).withSort(Comparator.comparing(File::name, names())),
            GridColumn.<File>of(text("date"), it -> cell(it.folder() ? "" : dateOf(it))).withWidth(Length.CONTENT).withSort(Comparator.comparingLong(File::modified)).withDescendingFirst().withVisible(() -> hasSpace(DATE)),
            GridColumn.<File>of(text("kind"), it -> cell(it.folder() ? text("folder").getString() : endingOf(it))).withWidth(Length.CONTENT).withSort(Comparator.comparing(FilePicker::endingOf, String.CASE_INSENSITIVE_ORDER)).withVisible(() -> hasSpace(KIND)),
            GridColumn.<File>of(text("size"), it -> cell(it.folder() ? "" : sizeOf(it))).withWidth(Length.CONTENT).withAlign(Align.END).withSort(Comparator.comparingLong(File::size)).withDescendingFirst().withVisible(() -> hasSpace(SIZE))
        ), this::click).setRowHeight(ROW).setFirst(Comparator.comparing(it -> !it.folder())).setOrder(new SortOrder(1, true));
        list.setHint(this::noneTitle, this::noneText);
        list.setDoubleClick(it -> {
            if (!it.folder()) choose(List.of(it.path()));
        });
        columns.add(tree).add(list).setHeight(Length.FILL);
        var wrong = new BookWidget(new Area(0, 0, 0, 9)) {
            @Override
            public void draw(Pen pen, float delta) {
                pen.text(text("wrong").getString(), getArea().x() + IconButton.SIZE + 5, getArea().y(), pen.getSkin().getNo());
            }
        };
        wrong.setWidth(Length.FILL);
        wrong.setVisible(() -> path.wrong);
        note = new Popover(new Content(new Column(6)
            .add(new TextLine(title).setStyle(TextStyle.HEADING).setAlign(Align.CENTER).setWidth(Length.FILL))
            .add(new Row(5).add(new IconButton(BookIcon.UP, text("up"), this::goUp).setEnabled(() -> folder != null && folder.getParent() != null)).add(path).add(search))
            .add(wrong)
            .add(columns)
            .add(new Row(5).add(new TextLine(text("missing")).setStyle(TextStyle.MUTED)).add(new TextButton(text("system"), ButtonStyle.NORMAL, this::changeToSystem).setIcon(BookIcon.OPEN)).add(new Spacer())
                .add(new TextButton(Component.translatable("gui.cancel"), ButtonStyle.NORMAL, this::close))
                .add(new TextButton(() -> confirm.apply(Math.max(1, getChosen().size())), ButtonStyle.PRIMARY, this::confirm).setEnabled(() -> !getChosen().isEmpty())))))
            .setCentered().setPadding(PADDING).setPrepare(this::prepare)
            .setPlace(this::place);
    }

    /** In the middle of the screen, no matter where the book is. */
    private Area place() {
        Area screen = BookLayout.screen();
        int width = Math.min(WIDEST, screen.w() - 2 * MARGIN);
        int height = Math.min(HIGHEST, screen.h() - 2 * MARGIN);
        var side = Length.fixed(Math.clamp((width - 2 * PADDING) / 5, NARROWEST_SIDE, WIDEST_SIDE));
        tree.setWidth(side);
        if (preview != null) preview.setWidth(side);
        return new Area(screen.x() + (screen.w() - width) / 2, screen.y() + (screen.h() - height) / 2, width, height);
    }

    private boolean hasSpace(int width) { return list.getArea().w() >= width; }

    private static BookWidget cell(String text) { return new TextLine(Component.literal(text)).setStyle(TextStyle.MUTED); }

    /** Without the dot. */
    private static String endingOf(File file) {
        int dot = file.folder() ? -1 : file.name().lastIndexOf('.');
        return dot > 0 ? file.name().substring(dot + 1) : "";
    }

    private static String dateOf(File file) {
        // Java separates the time with a narrow space that the font of Minecraft does not have.
        return DateTimeFormatter.ofLocalizedDateTime(FormatStyle.SHORT).withLocale(locale()).format(Instant.ofEpochMilli(file.modified()).atZone(ZoneId.systemDefault())).replace('\u202f', ' ');
    }

    private static String sizeOf(File file) {
        double size = Math.ceil(file.size() / 1024.0);
        var number = NumberFormat.getInstance(locale());
        number.setMaximumFractionDigits(size < 1024 ? 0 : 1);
        return size < 1024 ? number.format(size) + " KB" : size < 1024 * 1024 ? number.format(size / 1024) + " MB" : number.format(size / 1024 / 1024) + " GB";
    }

    private static Component text(String key) { return Component.translatable("bookbinder.files." + key); }

    /**
     * Shows only files with one of these endings.
     *
     * @param kind what such files are, for example "Schematics"
     * @param endings with or without the dot
     */
    public FilePicker setEndings(Component kind, List<String> endings) {
        this.kind = kind;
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
        this.preview = preview;
        columns.add(preview.setHeight(Length.FILL));
        return this;
    }

    public BookOverlay getOverlay() { return note; }

    /** Opens this note, or the window of the system if the player prefers that. */
    public void open() {
        if (Config.get().filePicker() == PickerPlace.SYSTEM) openSystem();
        else note.open();
    }

    /** From now on, because the player will miss the same folders the next time. */
    private void changeToSystem() {
        close();
        Config.get().setFilePicker(PickerPlace.SYSTEM);
        Toasts.show(BookToast.of("bookbinder", text("changed")).text(text("changed.text")).id("files"));
        openSystem();
    }

    private void openSystem() {
        var window = FileChooser.of(chosen).onFailed(() -> {
            // Without such a window, there is still this one.
            Config.get().setFilePicker(PickerPlace.BOOK);
            note.open();
        });
        if (!endings.isEmpty()) window = window.withEndings(kind, endings);
        (many ? window.withMany() : window).show();
    }

    public void close() { note.close(); }

    /** The file the player has clicked last, null without one. */
    public Path getShown() { return shown; }
    /** Null as long as it is still looking for the first one. */
    public Path getFolder() { return folder; }
    /** What the button at the end would take. */
    public List<Path> getChosen() {
        if (ticked.isEmpty()) return shown == null ? List.of() : List.of(shown);
        return list(it -> ticked.contains(it.path()), SearchQuery.EMPTY).stream().sorted(Comparator.comparing(File::name, names())).map(File::path).toList();
    }

    private void confirm() { choose(getChosen()); }

    private void choose(List<Path> files) {
        if (files.isEmpty()) return;
        close();
        chosen.accept(files);
    }

    private void prepare() {
        search.setText("");
        path.leave();
        ticked.clear();
        shown = null;
        this.wanted = null;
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
            wanted = null;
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

    /** What the player has typed. A file leads to its folder. */
    private void go(Path to, boolean isFile) {
        if (!isFile) {
            go(to);
            return;
        }
        go(to.getParent());
        shown = to;
        wanted = to;
        fill();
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

    private List<File> list(Predicate<File> filter, SearchQuery query) {
        var inside = folder == null ? null : folders.get(folder);
        return inside == null ? List.of() : inside.files().stream().filter(it -> fits(it) && filter.test(it) && query.matches(it.name())).toList();
    }

    private void fill() {
        list.setEntries(list(it -> true, query));
        var inside = folder == null ? null : folders.get(folder);
        if (inside == null) return;
        // They can disappear at any time.
        var there = new HashSet<Path>();
        for (File it : inside.files()) there.add(it.path());
        ticked.retainAll(there);
        if (shown != null && list(it -> it.path().equals(shown), SearchQuery.EMPTY).isEmpty()) shown = null;
        if (wanted == null) return;
        list.getEntries().stream().filter(it -> it.path().equals(wanted)).findFirst().ifPresent(list::reveal);
        wanted = null;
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

    /** Where the player is. After a click they can type where they want to go. */
    private final class PathLine extends Container {
        private static final int SIDE = 5;

        private String typed = "";
        private final TextInput input = new TextInput(text("path"), () -> typed, it -> {
            typed = it;
            wrong = false;
        }).setMaxLength(4096).setEnter(this::use);
        private boolean editing;
        /** Whether the field had the cursor already. */
        private boolean focused;
        private boolean wrong;
        /** Null if it does not look for anything. */
        private CompletableFuture<Found> looking;

        /** @param isFile whether it is not a folder. The path is null if there is no such file */
        private record Found(Path path, boolean isFile) {}

        private PathLine() {
            super(new Area(0, 0, 0, IconButton.SIZE));
            setWidth(Length.FILL);
        }

        @Override
        public List<BookWidget> getChildren() {
            if (!editing) return List.of();
            input.setArea(getArea());
            return List.of(input);
        }

        private void leave() {
            editing = false;
            wrong = false;
            looking = null;
        }

        @Override
        public boolean click(double x, double y, boolean doubleClick) {
            if (editing || folder == null) return super.click(x, y, doubleClick);
            typed = folder.toString();
            input.load();
            editing = true;
            focused = false;
            if (Minecraft.getInstance().gui.screen() instanceof BookbinderScreen book) book.focus(input);
            return true;
        }

        /** In the background, because a drive can be slow or far away. */
        private void use() {
            String text = typed.strip();
            Path from = folder;
            looking = CompletableFuture.supplyAsync(() -> find(text, from), Util.ioPool());
        }

        private static Found find(String text, Path from) {
            // Windows copies paths like this.
            if (text.length() > 1 && text.startsWith("\"") && text.endsWith("\"")) text = text.substring(1, text.length() - 1);
            if (text.equals("~") || text.startsWith("~/") || text.startsWith("~\\")) text = System.getProperty("user.home") + text.substring(1);
            try {
                Path path = from.resolve(text).normalize();
                if (Files.isDirectory(path)) return new Found(path, false);
                return new Found(Files.exists(path) ? path : null, true);
            } catch (InvalidPathException | SecurityException e) {
                return new Found(null, false);
            }
        }

        /** Escape only leaves the field. */
        @Override
        public boolean key(KeyEvent event) {
            if (!editing || !event.isEscape()) return false;
            leave();
            return true;
        }

        private void update() {
            if (looking != null && looking.isDone()) {
                var found = looking.join();
                looking = null;
                wrong = found.path == null;
                if (!wrong) {
                    leave();
                    go(found.path, found.isFile);
                }
            }
            if (!editing) return;
            var box = (FieldBox) input.getField().box();
            if (box.isFocused() && !focused) {
                focused = true;
                box.selectAll();
            } else if (!box.isFocused() && focused) leave();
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
            update();
            if (editing) {
                super.draw(pen, delta);
                return;
            }
            Area area = getArea();
            boolean hovered = pen.hovers(area);
            FieldBox.background(pen, area);
            // The end matters most, so the beginning is left out if it is too long.
            int room = area.w() - 2 * SIDE;
            String text = name();
            while (pen.measure(text) > room) {
                int next = text.indexOf(" / ", 2);
                if (next < 0) {
                    text = TextLayout.fit(text, room, pen::measure);
                    break;
                }
                text = "…" + text.substring(next);
            }
            var ink = pen.getSkin().getField();
            pen.text(text, area.x() + SIDE, area.y() + (area.h() - 7) / 2, ink.color(), ink.shadow());
            if (hovered) pen.setTooltip(List.of(Component.literal(folder.toString()), text("path.edit").copy().withStyle(ChatFormatting.GRAY)));
        }
    }

    /** The name of a file, with a box if the player can choose several. */
    private final class NameCell extends BookWidget {
        private final File file;

        private NameCell(File file) {
            super(new Area(0, 0, 60, ROW));
            this.file = file;
            setWidth(Length.FILL);
            setHeight(Length.FILL);
        }

        private boolean canBeTicked() { return many && !file.folder(); }

        @Override
        public void draw(Pen pen, float delta) {
            Area area = getArea();
            var colors = pen.getColors();
            int x = area.x();
            int middle = area.y() + area.h() / 2;
            if (canBeTicked()) {
                Area box = new Area(x, middle - TICK / 2, TICK, TICK);
                int color = pen.hovers(tickArea()) ? colors.text() : colors.muted();
                var g = pen.getGraphics();
                g.fill(box.x(), box.y(), box.x() + TICK, box.y() + 1, color);
                g.fill(box.x(), box.y() + TICK - 1, box.x() + TICK, box.y() + TICK, color);
                g.fill(box.x(), box.y() + 1, box.x() + 1, box.y() + TICK - 1, color);
                g.fill(box.x() + TICK - 1, box.y() + 1, box.x() + TICK, box.y() + TICK - 1, color);
                if (ticked.contains(file.path())) pen.icon(BookIcon.CHECK, box.x() + 1, box.y() + 2, pen.getSkin().getYes());
            } else if (file.folder()) {
                pen.icon(BookIcon.FOLDER, x, middle - BookIcon.FOLDER.getHeight() / 2, colors.number());
            }
            if (many || file.folder()) x += TICK + 5;
            // The ending has a column of its own, as long as there is space for it.
            String ending = endingOf(file);
            String name = ending.isEmpty() || !hasSpace(KIND) ? file.name() : file.name().substring(0, file.name().length() - ending.length() - 1);
            String fitted = TextLayout.fit(name, area.x() + area.w() - x, pen::measure);
            pen.marked(fitted, x, middle - 4, colors.text(), colors.shadow(), query);
            if (!fitted.equals(name) && pen.hovers(area)) pen.setTooltip(List.of(Component.literal(file.name())));
        }

        /** Larger than the box, so it is easy to hit. */
        private Area tickArea() { return new Area(getArea().x(), getArea().y(), TICK + 5, getArea().h()); }

        @Override
        public boolean click(double x, double y, boolean doubleClick) {
            if (!canBeTicked() || !tickArea().contains(x, y) || Util.getMillis() - went < PAUSE) return false;
            tick(file);
            return true;
        }
    }
}
