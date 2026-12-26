package me.tinyoverflow.bookbinder.example;

import java.util.List;
import me.tinyoverflow.bookbinder.api.BookColor;
import me.tinyoverflow.bookbinder.api.BookNote;
import me.tinyoverflow.bookbinder.api.BookPage;
import me.tinyoverflow.bookbinder.api.BookTab;
import me.tinyoverflow.bookbinder.api.BookbinderScreen;
import me.tinyoverflow.bookbinder.api.ButtonStyle;
import me.tinyoverflow.bookbinder.api.widget.Bar;
import me.tinyoverflow.bookbinder.api.widget.Column;
import me.tinyoverflow.bookbinder.api.widget.Paragraph;
import me.tinyoverflow.bookbinder.api.widget.SwitchRow;
import me.tinyoverflow.bookbinder.api.widget.TextButton;
import me.tinyoverflow.bookbinder.api.widget.TextInput;
import me.tinyoverflow.bookbinder.api.xml.XmlPage;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** A book with notes next to it: one for each entry of a list, one that never changes, and a page without. */
public class NoteBook extends BookbinderScreen {
    static final Identifier ID = id("notes");

    public final MobModel model = new MobModel();
    public final FigureModel figures = new FigureModel();
    public final ExhibitModel exhibits = new ExhibitModel();
    public String written = "";
    public int clicks;

    public NoteBook() {
        super(Component.literal("Notes"));
    }

    /** With an id, players can arrange the tabs and get a tab that leads to the settings. */
    @Override
    protected Identifier getBookId() {
        return ID;
    }

    @Override
    protected List<BookTab> tabs() {
        BookPage right = BookPage.right(Component.literal("Health"), new Column(6)
            .add(new Bar(model::getShare, () -> BookColor.RED))
            .add(new SwitchRow(Component.literal("Explain"), () -> model.explained, value -> model.explained = value)));

        // Texts, buttons and fields work on a note as they do on a page.
        var paper = new Column(6).setScrolling()
            .add(new Paragraph(Component.literal("A note can have anything on it that a page can have. If there is too much, it scrolls.")))
            .add(new TextInput(Component.literal("Your notes"), () -> written, text -> written = text))
            .add(new TextButton(Component.literal("Click"), ButtonStyle.PRIMARY, () -> clicks++))
            .add(new Paragraph(Component.literal("It is a good place for explanations, because it does not cover what they are about. In a small window only its corner looks out, so do not put anything here that players must not miss.")));
        BookPage noted = BookPage.left(Component.literal("One note"), new Column(4)
                .add(new Paragraph(Component.literal("This note is always the same."))))
            .withNote(BookNote.of(Component.literal("Everything fits"), paper));

        BookPage plain = BookPage.left(Component.literal("No note"), new Column(4)
            .add(new Paragraph(Component.literal("This page needs none, so it moves behind the book. The book itself stays where it is."))));
        return List.of(
            new BookTab(id("mobs"), Component.literal("Mobs"), () -> new ItemStack(Items.BONE), XmlPage.left(id("mobs"), model), right),
            new BookTab(id("note"), Component.literal("One note"), () -> new ItemStack(Items.PAPER), noted, BookPage.EMPTY),
            new BookTab(id("plain"), Component.literal("No note"), () -> new ItemStack(Items.BOOK), plain, BookPage.EMPTY),
            new BookTab(id("figures"), Component.literal("Figures"), () -> new ItemStack(Items.ARMOR_STAND), XmlPage.left(id("figures"), figures), XmlPage.right(id("figure"), figures)),
            new BookTab(id("exhibits"), Component.literal("Blocks and items"), () -> new ItemStack(Items.FURNACE), XmlPage.left(id("exhibits"), exhibits), XmlPage.right(id("exhibit"), exhibits)));
    }

    static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath("bookbinder-example", path);
    }
}
