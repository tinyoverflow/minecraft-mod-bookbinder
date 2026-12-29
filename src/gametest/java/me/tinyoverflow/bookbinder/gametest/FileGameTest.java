package me.tinyoverflow.bookbinder.gametest;

import com.mojang.blaze3d.platform.InputConstants;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import me.tinyoverflow.bookbinder.api.Area;
import me.tinyoverflow.bookbinder.api.BookIcon;
import me.tinyoverflow.bookbinder.api.BookPage;
import me.tinyoverflow.bookbinder.api.BookTab;
import me.tinyoverflow.bookbinder.api.BookbinderScreen;
import me.tinyoverflow.bookbinder.api.Design;
import me.tinyoverflow.bookbinder.api.Pen;
import me.tinyoverflow.bookbinder.api.widget.BookWidget;
import me.tinyoverflow.bookbinder.api.widget.DataGrid;
import me.tinyoverflow.bookbinder.api.widget.FilePicker;
import me.tinyoverflow.bookbinder.api.widget.IconButton;
import me.tinyoverflow.bookbinder.api.widget.TextButton;
import me.tinyoverflow.bookbinder.api.widget.TextLine;
import me.tinyoverflow.bookbinder.internal.Config;
import me.tinyoverflow.bookbinder.internal.files.Folders;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import static me.tinyoverflow.bookbinder.gametest.SkinGameTest.check;

/** Chooses files in the note above the book. */
public class FileGameTest implements FabricClientGameTest {
    private static final class FileBook extends BookbinderScreen {
        private final List<Path> chosen = new ArrayList<>();
        private final List<Path> visited = new ArrayList<>();
        private final FilePicker picker;

        private FileBook(Path folder) {
            super(Component.literal("Files"));
            picker = new FilePicker(Component.literal("Add schematics"), chosen::addAll).setEndings(Component.literal("Schematics"), List.of("schem", ".nbt")).setMany().setFolder(() -> folder, visited::add);
            picker.setPreview(new TextLine(() -> Component.literal(picker.getShown() == null ? "Nothing" : picker.getShown().getFileName().toString())));
        }

        @Override
        protected List<BookTab> tabs() {
            var opens = new IconButton(BookIcon.IMPORT, () -> Component.literal("Add"), picker);
            opens.setArea(new Area(20, 20, IconButton.SIZE, IconButton.SIZE));
            return List.of(new BookTab(Identifier.fromNamespaceAndPath("bookbinder-example", "files"), Component.literal("Files"), () -> new ItemStack(Items.MAP), new BookPage() {
                @Override
                public void draw(Pen pen, float delta) {}

                @Override
                public List<BookWidget> widgets() { return List.of(opens); }
            }, BookPage.EMPTY));
        }
    }

    private ClientGameTestContext context;
    private Driver driver;

    private static List<BookWidget> all(BookWidget widget) {
        var all = new ArrayList<BookWidget>(List.of(widget));
        for (BookWidget it : widget.getChildren()) all.addAll(all(it));
        return all;
    }

    private BookWidget widget(FileBook book, Predicate<BookWidget> filter) {
        return context.computeOnClient(client -> all(book.picker.getOverlay()).stream().filter(filter).findFirst().orElseThrow());
    }

    @SuppressWarnings("unchecked")
    private DataGrid<Folders.File> list(FileBook book) { return (DataGrid<Folders.File>) widget(book, DataGrid.class::isInstance); }

    private List<String> names(FileBook book) {
        var list = list(book);
        return context.computeOnClient(client -> list.getEntries().stream().map(Folders.File::name).toList());
    }

    private Area row(FileBook book, String name) {
        var list = list(book);
        return context.computeOnClient(client -> list.getEntryArea(list.getEntries().stream().filter(it -> it.name().equals(name)).findFirst().orElseThrow()));
    }

    private void tick(FileBook book, String name) {
        Area row = row(book, name);
        driver.click(row.x() + 7, row.getCenterY());
    }

    private void open(FileBook book) {
        driver.click(28, 28);
        context.waitFor(client -> book.picker.getFolder() != null);
        context.waitTicks(15);
    }

    private void button(FileBook book, int fromEnd) {
        var buttons = context.computeOnClient(client -> all(book.picker.getOverlay()).stream().filter(TextButton.class::isInstance).toList());
        driver.click(buttons.get(buttons.size() - fromEnd).getArea());
        context.waitTicks(10);
    }

    @Override
    public void runTest(ClientGameTestContext context) {
        this.context = context;
        driver = new Driver(context);
        driver.window(1920, 1080, 3);
        context.runOnClient(client -> Config.get().setDesign(Design.LIGHT));
        try (var game = context.worldBuilder().create()) {
            var folder = context.computeOnClient(client -> client.gameDirectory.toPath()).toAbsolutePath().normalize().resolve("Everything I have built so far");
            Files.createDirectories(folder.resolve("Towns/Old"));
            Files.createDirectories(folder.resolve(".hidden"));
            int age = 0;
            for (String it : List.of("house.schem", "Mill with a very long name that nobody can read.NBT", "photo.png", "Towns/church.schem", "Towns/tower.schem", "Towns/wall.nbt"))
                Files.setLastModifiedTime(Files.writeString(folder.resolve(it), "?"), FileTime.fromMillis(1_700_000_000_000L - 100_000_000L * age++));
            files(folder);
            context.setScreen(() -> null);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private void files(Path folder) throws IOException {
        var book = context.computeOnClient(client -> new FileBook(folder));
        context.setScreen(() -> book);
        context.waitTicks(3);
        open(book);
        check(names(book).equals(List.of("Towns", "house.schem", "Mill with a very long name that nobody can read.NBT")), "Files: " + names(book));
        driver.click(row(book, "house.schem"));
        driver.point(-500, -500);
        context.waitTicks(3);
        context.takeScreenshot("files");
        check(book.picker.getChosen().equals(List.of(folder.resolve("house.schem"))), "Shown: " + book.picker.getChosen());

        // The second click of a double click does not hit what is inside.
        Area towns = row(book, "Towns");
        driver.click(towns);
        driver.click(towns);
        // It is read in the background.
        context.waitFor(client -> !names(client, book).isEmpty() && !names(client, book).contains("Towns"), 200);
        context.waitTicks(15);
        check(names(book).equals(List.of("Old", "church.schem", "tower.schem", "wall.nbt")), "Inside: " + names(book));
        check(book.visited.equals(List.of(folder, folder.resolve("Towns"))), "Visited: " + book.visited);
        tick(book, "wall.nbt");
        tick(book, "tower.schem");
        driver.point(-500, -500);
        context.runOnClient(client -> Config.get().setDesign(Design.DARK));
        context.waitTicks(3);
        context.takeScreenshot("files-dark");
        context.runOnClient(client -> Config.get().setDesign(Design.LIGHT));

        Files.writeString(folder.resolve("Towns/new.schem"), "?");
        context.waitFor(client -> names(client, book).contains("new.schem"), 200);
        context.getInput().typeChars("wa");
        context.waitTicks(3);
        check(names(book).equals(List.of("wall.nbt")), "Found: " + names(book));
        button(book, 1);
        check(book.chosen.equals(List.of(folder.resolve("Towns/tower.schem"), folder.resolve("Towns/wall.nbt"))), "Chosen: " + book.chosen);
        check(!book.picker.getOverlay().isOpen(), "It is still open");

        // It opens where the player was, and goes up from there.
        open(book);
        check(folder.resolve("Towns").equals(book.picker.getFolder()), "Folder: " + book.picker.getFolder());
        driver.click(widget(book, IconButton.class::isInstance).getArea());
        context.waitTicks(15);
        check(folder.equals(book.picker.getFolder()), "Above: " + book.picker.getFolder());
        driver.window(960, 540, 2);
        driver.point(-500, -500);
        context.waitTicks(5);
        context.takeScreenshot("files-small");
        driver.window(1920, 1080, 3);
        context.waitTicks(3);
        path(book, folder);
        context.getInput().pressKey(InputConstants.KEY_ESCAPE);
        context.waitTicks(10);
        check(book.chosen.size() == 2 && !book.picker.getOverlay().isOpen(), "Escape: " + book.chosen + ", open: " + book.picker.getOverlay().isOpen());
    }

    private void type(FileBook book, String path) {
        var line = widget(book, it -> it.getClass().getSimpleName().equals("PathLine"));
        if (context.computeOnClient(client -> !line.getChildren().isEmpty())) context.getInput().pressKey(InputConstants.KEY_ESCAPE);
        driver.click(line.getArea());
        context.waitTicks(3);
        // What is there already is selected.
        context.getInput().typeChars(path);
        context.waitTicks(2);
    }

    private void path(FileBook book, Path folder) {
        type(book, "Towns/nowhere");
        context.getInput().pressKey(InputConstants.KEY_RETURN);
        context.waitTicks(10);
        context.takeScreenshot("files-path");
        check(folder.equals(book.picker.getFolder()), "It went somewhere: " + book.picker.getFolder());
        type(book, "Towns/church.schem");
        context.getInput().pressKey(InputConstants.KEY_RETURN);
        context.waitTicks(15);
        check(folder.resolve("Towns").equals(book.picker.getFolder()) && folder.resolve("Towns/church.schem").equals(book.picker.getShown()), "Typed: " + book.picker.getFolder() + ", " + book.picker.getShown());
        type(book, folder.toString());
        context.getInput().pressKey(InputConstants.KEY_ESCAPE);
        context.waitTicks(5);
        check(book.picker.getOverlay().isOpen() && folder.resolve("Towns").equals(book.picker.getFolder()), "Escape does more than to leave the field");

        // By name, folders first.
        var list = list(book);
        Area title = context.computeOnClient(client -> list.getArea());
        driver.click(title.x() + 20, title.y() + 6);
        context.waitTicks(3);
        check(names(book).equals(List.of("Old", "church.schem", "new.schem", "tower.schem", "wall.nbt")), "By name: " + names(book));
        driver.click(title.x() + 20, title.y() + 6);
        context.waitTicks(3);
        check(names(book).equals(List.of("Old", "wall.nbt", "tower.schem", "new.schem", "church.schem")), "The other way around: " + names(book));
    }

    @SuppressWarnings("unchecked")
    private static List<String> names(net.minecraft.client.Minecraft client, FileBook book) {
        return ((DataGrid<Folders.File>) all(book.picker.getOverlay()).stream().filter(DataGrid.class::isInstance).findFirst().orElseThrow()).getEntries().stream().map(Folders.File::name).toList();
    }
}
