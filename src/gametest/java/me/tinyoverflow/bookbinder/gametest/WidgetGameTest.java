package me.tinyoverflow.bookbinder.gametest;

import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.gui.components.EditBox;
import static me.tinyoverflow.bookbinder.gametest.SkinGameTest.check;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.stream.IntStream;
import me.tinyoverflow.bookbinder.api.TabSide;
import me.tinyoverflow.bookbinder.internal.BookClock;
import me.tinyoverflow.bookbinder.internal.BookLayout;
import me.tinyoverflow.bookbinder.api.Area;
import me.tinyoverflow.bookbinder.api.BookPage;
import me.tinyoverflow.bookbinder.api.BookTab;
import me.tinyoverflow.bookbinder.api.BookbinderScreen;
import me.tinyoverflow.bookbinder.api.Design;
import me.tinyoverflow.bookbinder.api.widget.BookWidget;
import me.tinyoverflow.bookbinder.api.widget.ColorPicker;
import me.tinyoverflow.bookbinder.api.widget.ItemGrid;
import me.tinyoverflow.bookbinder.api.widget.ItemPicker;
import me.tinyoverflow.bookbinder.api.widget.Popover;
import me.tinyoverflow.bookbinder.api.widget.SortOrder;
import me.tinyoverflow.bookbinder.api.widget.TextArea;
import me.tinyoverflow.bookbinder.api.widget.TextInput;
import me.tinyoverflow.bookbinder.api.xml.XmlPage;
import me.tinyoverflow.bookbinder.example.ExampleBook;
import me.tinyoverflow.bookbinder.example.SettingsModel;
import me.tinyoverflow.bookbinder.example.StockBook;
import me.tinyoverflow.bookbinder.internal.Config;
import me.tinyoverflow.bookbinder.internal.NoteOpening;
import me.tinyoverflow.bookbinder.internal.Reloads;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Uses every widget with mouse and keyboard. */
public class WidgetGameTest implements FabricClientGameTest {
    private static final int LEFT = InputConstants.MOUSE_BUTTON_LEFT;
    /** Long enough for something to open or close. */
    private static final int ANIMATION = 6;
    private ClientGameTestContext context;

    @Override
    public void runTest(ClientGameTestContext context) {
        this.context = context;
        try (var game = context.worldBuilder().create()) {
            window(1680, 944, 4);
            switchesAndChoices();
            showsWholeText();
            openThingsGetAllInput();
            choicesInAColumn();
            slider();
            numbers();
            colors();
            items();
            buttons();
            withoutAnimations();
            fading();
            searching();
            sorting();
            lists();
            grids();
            texts();
            longTexts();
            textsInAColumn();
            notesInNotes();
            pickersOnAPage();
            smallWidgets();
            xml();
            changingPage();
            tiles();
            shorterTexts();
            pickerThatMoves();
            screenshots();
        }
    }

    private void switchesAndChoices() {
        open(0);
        click(100, 40);
        book(book -> check(book.on, "The switch did not turn on"));
        click(100, 64);
        context.waitTicks(ANIMATION);
        // Unfolds over the row, 20 for each value.
        point(170, 104);
        book(book -> check("c".equals(book.choices.getPeeked()), "Peeked: " + book.choices.getPeeked()));
        click(170, 104);
        book(book -> check(book.choice.equals("c") && !book.choices.getOverlay().isOpen(), "Chosen: " + book.choice));
        context.waitTicks(ANIMATION);
        book(book -> book.choice = "gone");
        click(100, 64);
        context.waitTicks(ANIMATION);
        click(300, 200);
        book(book -> check(book.choice.equals("gone") && !book.choices.getOverlay().isOpen(), "Changed by a click next to it: " + book.choice));
    }

    private void openThingsGetAllInput() {
        open(0);
        click(100, 64);
        context.waitTicks(ANIMATION);
        Area tab = BookLayout.tab(TabSide.LEFT, 1);
        click(tab.getCenterX(), tab.getCenterY());
        book(book -> check(book.getTab().id().getPath().equals("rows"), "The tab below got the click"));
        context.waitTicks(ANIMATION);

        click(100, 64);
        window(1000, 700, 2);
        book(book -> check(book.choices.getOverlay().isOpen(), "Closed by resizing"));
        window(1680, 944, 4);
        context.getInput().pressKey(InputConstants.KEY_ESCAPE);
        context.waitTick();
        book(book -> check(!book.choices.getOverlay().isOpen(), "Escape does not close the note"));
        context.waitTicks(ANIMATION);

        click(100, 64);
        book(book -> {
            book.openTab(tab(book, 1));
            check(!book.choices.getOverlay().isShowing(), "Still there on another tab");
        });
        tab(0);
        context.getInput().pressKey(InputConstants.KEY_ESCAPE);
        context.waitTicks(2);
        context.runOnClient(client -> check(client.gui.screen() == null, "Escape does not close the book"));
    }

    private static BookTab tab(WidgetBook book, int index) {
        return book.tabs().get(index);
    }

    private void choicesInAColumn() {
        open(0);
        point(300, 150);
        context.getInput().scroll(-20);
        context.waitTicks(20);
        book(book -> {
            check(book.column.getScroll().getOffset() == book.column.getScroll().getMax(), "Not at the end: " + book.column.getScroll().getOffset());
            check(book.column.getChildren().getLast().getArea().w() == 167, "No room for the scroll bar");
        });
        click(300, 194);
        context.waitTicks(ANIMATION);
        book(book -> {
            var sheet = book.column.getChildren().getLast().getOverlay();
            check(sheet.isOpen() && sheet.getArea().y() + sheet.getArea().h() <= 212, "Outside of the book: " + sheet.getArea());
        });
        context.takeScreenshot("choice-at-the-end");
        clickIn(book -> book.column.getChildren().getLast().getOverlay(), .5, .5);
        book(book -> check(book.columnChoices.equals(List.of("x", "x", "x", "x", "x", "x", "x", "y")), "Chosen: " + book.columnChoices));
        context.waitTicks(ANIMATION);
        // A row is there, but scrolled out of the view.
        book(book -> check(book.column.getChildren().getFirst().getArea().y() < 104, "Not scrolled"));
    }

    private void slider() {
        open(0);
        point(100, 98);
        context.getInput().holdMouse(LEFT);
        context.waitTick();
        point(600, 10);
        book(book -> check(book.distance == 128 && book.distanceChanges <= 2, "Dragged to " + book.distance + " with " + book.distanceChanges + " changes"));
        point(-50, 98);
        context.getInput().releaseMouse(LEFT);
        context.waitTick();
        point(100, 98);
        book(book -> check(book.distance == 16, "Released at " + book.distance));
        // Only for those that want it.
        context.getInput().scroll(1);
        context.waitTick();
        book(book -> {
            check(book.distance == 16, "The wheel changed it");
            book.slider.setWheel();
        });
        context.getInput().scroll(1);
        context.waitTick();
        book(book -> check(book.distance == 24, "One step up: " + book.distance));
        for (int i = 0; i < 2; i++) context.getInput().scroll(-1);
        context.waitTick();
        book(book -> check(book.distance == 16, "Down to the end: " + book.distance));
    }

    private void numbers() {
        open(0);
        click(178, 120);
        book(book -> check(book.number == 6, "Plus: " + book.number));
        click(128, 120);
        click(128, 120);
        book(book -> check(book.number == 4, "Minus: " + book.number));
        number("999", 60);
        number("abc", 60);
        number("-5", 1);
        click(128, 120);
        book(book -> check(book.number == 1, "Below the minimum: " + book.number));
        // Nothing typed, so a value the row would not choose itself stays.
        book(book -> book.number = 999);
        click(155, 120);
        click(300, 210);
        book(book -> check(book.number == 999, "Changed without typing: " + book.number));
        click(155, 120);
        book(book -> book.number = 8);
        click(300, 210);
        book(book -> check(book.number == 8, "Overwrote a newer value: " + book.number));
        number("12", 12);
        click(155, 120);
        context.getInput().typeChars("7");
        context.getInput().pressKey(InputConstants.KEY_RETURN);
        context.waitTick();
        book(book -> check(book.number == 7 && book.getFocused() != null, "Enter: " + book.number));
        var book = context.computeOnClient(client -> (WidgetBook) client.gui.screen());
        context.getInput().typeChars("33");
        context.getInput().pressKey(InputConstants.KEY_ESCAPE);
        context.waitTicks(2);
        check(book.saved == 33, "Lost by closing the book: " + book.saved);
    }

    private void number(String typed, int expected) {
        click(155, 120);
        context.getInput().typeChars(typed);
        click(300, 210);
        book(book -> check(book.number == expected, "Typed " + typed + ": " + book.number));
    }

    private void colors() {
        open(0);
        click(100, 144);
        context.waitTicks(ANIMATION);
        book(book -> {
            Area area = book.colors.getOverlay().getArea();
            check(area.y() + area.h() <= 212, "Outside of the book: " + area);
            check(book.getFocused() == null, "The code has the focus");
        });
        context.takeScreenshot("color");
        clickIn(book -> book.colors.getOverlay(), .2, .8);
        context.getInput().typeChars("#ff80");
        context.waitTick();
        book(book -> check(book.color == 0x3366cc, "Changed by half a code: " + Integer.toHexString(book.color)));
        context.getInput().typeChars("00");
        context.waitTick();
        book(book -> check(book.color == 0xff8000, "Code: " + Integer.toHexString(book.color)));

        // To black and back, the hue stays.
        drag(book -> book.colors.getOverlay(), .5, .4, .5, 5);
        book(book -> check(book.color == 0, "Not black: " + Integer.toHexString(book.color)));
        drag(book -> book.colors.getOverlay(), .5, .4, 5, -5);
        book(book -> check(book.color == 0xff8000, "Lost the hue: " + Integer.toHexString(book.color)));
        // Closed while the mouse is still down
        double[] middle = inside(book -> book.colors.getOverlay(), .5, .4);
        point(middle[0], middle[1]);
        context.getInput().holdMouse(LEFT);
        context.waitTick();
        context.getInput().pressKey(InputConstants.KEY_ESCAPE);
        context.waitTick();
        int color = context.computeOnClient(client -> ((WidgetBook) client.gui.screen()).color);
        point(middle[0] + 20, middle[1] + 20);
        context.getInput().releaseMouse(LEFT);
        context.waitTicks(ANIMATION);
        book(book -> check(book.color == color, "Still held after closing: " + Integer.toHexString(book.color)));
    }

    private void items() {
        open(0);
        click(100, 168);
        context.waitTicks(ANIMATION);
        book(book -> check(sheet(book).getFound().size() > 1000, "Items: " + sheet(book).getFound().size()));
        context.getInput().typeChars("sword");
        context.waitTick();
        book(book -> check(!sheet(book).getFound().isEmpty() && sheet(book).getFound().stream().allMatch(it -> it.toString().contains("sword")),
            "Found: " + sheet(book).getFound()));
        context.takeScreenshot("items");
        window(1000, 700, 2);
        context.getInput().typeChars("zzz");
        context.waitTick();
        book(book -> check(sheet(book).getFound().isEmpty() && book.item.getOverlay().isOpen(), "Lost the text or the focus after resizing"));
        window(1680, 944, 4);
        for (int i = 0; i < 8; i++) context.getInput().pressKey(InputConstants.KEY_BACKSPACE);
        context.getInput().typeChars("daimond");
        context.waitTick();
        book(book -> check(sheet(book).getFound().getFirst() == Items.DIAMOND, "First: " + sheet(book).getFound().getFirst()));
        clickIn(book -> book.item.getOverlay(), .1, .25);
        book(book -> check(book.chosen == Items.DIAMOND, "Chosen: " + book.chosen));
        context.waitTicks(ANIMATION);
    }

    private static ItemPicker sheet(WidgetBook book) {
        return (ItemPicker) book.item.getOverlay().getChildren().getFirst();
    }

    private void withoutAnimations() {
        context.runOnClient(client -> Config.get().setAnimations(false));
        open(0);
        click(300, 38);
        book(book -> check(book.confirm.getOverlay().getProgress() == 1, "The note still moves"));
        // Otherwise it is a double click, which the note ignores.
        context.waitTicks(ANIMATION);
        clickIn(book -> book.confirm.getOverlay(), .3, .85);
        book(book -> check(!book.confirm.getOverlay().isShowing(), "The note still closes"));
        context.runOnClient(client -> Config.get().setAnimations(true));
    }

    /** With a clock that stands still, because it only takes a moment. */
    private void fading() {
        var clock = BookClock.millis;
        long now = clock.getAsLong();
        try {
            open(0);
            BookClock.millis = () -> now;
            clickIn(book -> book.item, .8, .5);
            book(book -> check(book.item.getOverlay().isOpen() && book.item.getOverlay().getProgress() == 0, "Opened at once"));
            for (int after : new int[] {15, 40, 120}) {
                BookClock.millis = () -> now + after;
                context.waitTicks(2);
                context.takeScreenshot("note-fading-" + after);
            }
            BookClock.millis = () -> now + 500;
            context.waitTicks(2);
            book(book -> check(book.item.getOverlay().getProgress() == 1, "It does not come completely"));
            context.getInput().pressKey(InputConstants.KEY_ESCAPE);
            BookClock.millis = () -> now + 700;
            context.waitTicks(2);
            book(book -> check(!book.item.getOverlay().isOpen() && book.item.getOverlay().isShowing(), "Closed at once"));
            context.takeScreenshot("note-fading-away");
            BookClock.millis = () -> now + 1000;
            context.waitTicks(2);
            book(book -> check(!book.item.getOverlay().isShowing(), "Still there"));

            clickIn(book -> book.choices, .8, .5);
            BookClock.millis = () -> now + 1030;
            context.waitTicks(2);
            context.takeScreenshot("note-fading-choices");
            context.runOnClient(client -> Config.get().setNoteOpening(NoteOpening.UNFOLD));
            context.waitTicks(2);
            context.takeScreenshot("note-unfolding");
        } finally {
            BookClock.millis = clock;
            context.runOnClient(client -> Config.get().setNoteOpening(NoteOpening.FADE));
        }
        context.waitTicks(ANIMATION);
        context.getInput().pressKey(InputConstants.KEY_ESCAPE);
        context.waitTicks(ANIMATION);
    }

    private void buttons() {
        open(0);
        click(300, 38);
        context.waitTicks(ANIMATION);
        book(book -> check(book.confirm.getOverlay().getArea().w() == 180, "The note is as wide as its text: " + book.confirm.getOverlay().getArea().w()));
        context.takeScreenshot("confirm");
        context.getInput().pressKey(InputConstants.KEY_RETURN);
        clickIn(book -> book.confirm.getOverlay(), .3, .85);
        context.waitTicks(ANIMATION);
        click(300, 38);
        click(20, 200);
        context.waitTicks(ANIMATION);
        click(300, 38);
        context.getInput().pressKey(InputConstants.KEY_ESCAPE);
        context.waitTicks(ANIMATION);
        book(book -> check(book.confirmed == 0, "Confirmed without a click on the button"));
        click(300, 38);
        clickIn(book -> book.confirm.getOverlay(), .75, .85);
        book(book -> check(book.confirmed == 0 && book.confirm.getOverlay().isOpen(), "A double click confirmed"));
        context.waitTicks(ANIMATION);
        clickIn(book -> book.confirm.getOverlay(), .75, .85);
        clickIn(book -> book.confirm.getOverlay(), .75, .85);
        book(book -> check(book.confirmed == 1, "Confirmed: " + book.confirmed));
        context.waitTicks(ANIMATION);
        click(300, 62);
        book(book -> check(book.disabledClicks == 0, "A disabled button was clicked"));

        click(214, 86);
        for (int i = 0; i < 5; i++) click(374, 86);
        book(book -> {
            check(book.turner.getPage() == 2, "Page: " + book.turner.getPage());
            book.pages = 1;
            check(book.turner.getPage() == 0, "A page that is gone: " + book.turner.getPage());
        });
    }

    private void searching() {
        open(1);
        type("abc");
        book(book -> check(book.search.getText().equals("abc"), "Typed: " + book.search.getText()));
        click(166, 37);
        type("d");
        book(book -> check(book.search.getText().equals("d"), "Not cleared or without focus: " + book.search.getText()));
        // Next to the text the cursor goes to its beginning.
        context.waitTicks(10); // Otherwise it is a double click.
        click(17, 31);
        type("c");
        book(book -> check(book.search.getText().equals("cd"), "Cursor: " + book.search.getText()));
        window(1000, 700, 2);
        type("x");
        book(book -> check(book.search.getText().equals("cxd") || book.search.getText().equals("cdx"), "After resizing: " + book.search.getText()));
        window(1680, 944, 4);
        context.getInput().pressKey(InputConstants.KEY_ESCAPE);
        context.waitTick();
        book(book -> check(book.search.getText().isEmpty(), "Escape does not clear the field"));
    }

    private void sorting() {
        open(1);
        click(182, 37);
        context.waitTicks(ANIMATION);
        clickIn(book -> book.sortNote(), .5, .75);
        order(new SortOrder(1, true));
        clickIn(book -> book.sortNote(), .5, .75);
        order(new SortOrder(1, false));
        context.takeScreenshot("sorting");
        clickIn(book -> book.sortNote(), .5, .25);
        order(new SortOrder(0, false));
        click(300, 200);
        book(book -> check(!book.sortNote().isOpen(), "Still open after a click next to it"));
        type("a");
        book(book -> check(book.search.getText().equals("a"), "The field lost its focus"));
        context.waitTicks(ANIMATION);
    }

    private void order(SortOrder expected) {
        book(book -> check(book.order.equals(expected) && book.sortNote().isOpen(), "Order: " + book.order));
    }

    private void lists() {
        open(1);
        book(book -> book.list.setEntries(IntStream.range(0, 20).mapToObj(i -> "Entry " + i).toList()));
        click(60, 50 + 48 + 10);
        book(book -> check(book.entry.equals("Entry 2"), "Clicked: " + book.entry));
        point(60, 60);
        context.getInput().scroll(-1);
        context.waitTicks(10);
        click(60, 60);
        book(book -> {
            check(book.list.getScroll().getOffset() == 22, "Scrolled: " + book.list.getScroll().getOffset());
            check(book.entry.equals("Entry 1"), "Clicked after scrolling: " + book.entry);
            book.list.setEntries(List.of("Other"));
            check(book.list.getScroll().getOffset() == 0 && book.list.getSelected() == null, "Selected: " + book.list.getSelected());
            book.list.setEntries(List.of());
        });
        context.takeScreenshot("nothing-found");
    }

    private void grids() {
        open(1);
        book(book -> {
            book.grid.setItems(Collections.nCopies(46, ItemGrid.Slot.of(new ItemStack(Items.COBBLESTONE, 64))));
            check(book.grid.getColumns() == 9 && book.grid.getScroll().canScroll(), "Columns: " + book.grid.getColumns());
        });
        click(206 + 8 * 19 + 8, 40);
        book(book -> {
            check(book.slot == 8, "Slot: " + book.slot);
            book.grid.setColumns(5);
            check(book.grid.getColumns() == 5, "Columns: " + book.grid.getColumns());
            book.grid.setItems(List.of());
        });
    }

    private void texts() {
        open(2);
        // The title belongs to the field.
        click(30, 40);
        type("Barn");
        book(book -> check(book.name.equals("Barn"), "Name: " + book.name));
        type("house");
        book(book -> check(book.name.equals("Barnhous"), "Longer than allowed: " + book.name));

        click(100, 70);
        type("one");
        context.getInput().pressKey(InputConstants.KEY_RETURN);
        type("two");
        context.getInput().pressKey(InputConstants.KEY_UP);
        type("x");
        book(book -> check(book.note.equals("onex\ntwo"), "Lines: " + book.note));
        window(1000, 700, 2);
        type("y");
        book(book -> check(book.note.equals("onexy\ntwo"), "After resizing: " + book.note));
        window(1680, 944, 4);
        selectAll();
        type("hello world");
        context.waitTicks(ANIMATION);
        click(55, 63);
        click(55, 63);
        type("x");
        book(book -> check(book.note.equals("hello x"), "A double click does not mark a word: " + book.note));

        // Somebody else changes it.
        click(30, 40);
        book(book -> book.note = "other");
        context.waitTicks(ANIMATION);
        click(170, 63);
        type("!");
        book(book -> {
            check(book.note.equals("other!"), "Not the new text: " + book.note);
            book.noted = false;
        });
        context.waitTick();
        book(book -> check(book.getFocused() == null, "An invisible field has the focus"));
        type("lost");
        book(book -> check(book.note.equals("other!"), "Typed into an invisible field: " + book.note));
    }

    /** The simulated keyboard does not say that Control is held. */
    private void selectAll() {
        context.runOnClient(client -> client.gui.screen().keyPressed(new KeyEvent(InputConstants.KEY_A, 'a', InputConstants.MOD_CONTROL)));
        context.waitTick();
    }

    private void longTexts() {
        open(2);
        click(100, 70);
        book(book -> check(book.noteArea.getArea().h() == 38, "Height: " + book.noteArea.getArea().h()));
        // No spaces, so it has to break inside of the word.
        type("m".repeat(120));
        context.waitTicks(10);
        book(book -> {
            check(book.noteArea.getArea().h() == 58, "Did not grow: " + book.noteArea.getArea().h());
            check(!book.noteArea.getScroll().canScroll(), "Scrolls without a reason");
        });
        type("m".repeat(300));
        context.waitTicks(10);
        book(book -> {
            var scroll = book.noteArea.getScroll();
            check(book.note.length() == 400, "Limit: " + book.note.length());
            check(book.noteArea.getArea().h() == 68 && scroll.canScroll() && scroll.getOffset() == scroll.getMax(), "The cursor is not visible: " + scroll.getOffset());
        });
        context.takeScreenshot("text-limit");
        point(100, 70);
        context.getInput().scroll(20);
        context.waitTicks(10);
        book(book -> check(book.noteArea.getScroll().getOffset() == 0, "The mouse wheel does not scroll it"));
        context.getInput().pressKey(InputConstants.KEY_BACKSPACE);
        context.waitTicks(10);
        book(book -> check(book.note.length() == 399 && book.noteArea.getScroll().getOffset() == book.noteArea.getScroll().getMax(), "Deleted where nobody can see it"));
        selectAll();
        context.takeScreenshot("text-selected");
        context.getInput().pressKey(InputConstants.KEY_DELETE);
        context.waitTicks(2);
        book(book -> check(book.note.isEmpty() && book.noteArea.getArea().h() == 38, "Not empty: " + book.note));
    }

    private void textsInAColumn() {
        open(2);
        click(300, 50);
        point(300, 100);
        context.getInput().scroll(-20);
        context.waitTicks(10);
        book(book -> check(book.manyAreas.getScroll().getOffset() == book.manyAreas.getScroll().getMax(), "Not at the end"));
        type("a");
        context.waitTicks(10);
        book(book -> check(book.many[0].equals("a") && book.manyAreas.getScroll().getOffset() <= 4, "Typed where nobody can see it: " + book.manyAreas.getScroll().getOffset()));
    }

    private void notesInNotes() {
        open(3);
        click(20, 38);
        context.waitTicks(ANIMATION);
        clickIn(book -> book.noteName, .5, .5);
        type("ab");
        context.getInput().pressKey(InputConstants.KEY_RETURN);
        context.waitTick();
        book(book -> check(book.name.equals("ab") && book.entered == 1, "Typed: " + book.name + ", entered: " + book.entered));
        clickIn(book -> book.noteChoice, .5, .5);
        context.waitTicks(ANIMATION);
        context.takeScreenshot("note-in-note");
        book(book -> check(book.noteChoice.getOverlay().isOpen() && book.getFocused() == null, "The note on the note did not open"));
        // Only what is on top closes.
        context.getInput().pressKey(InputConstants.KEY_ESCAPE);
        context.waitTicks(ANIMATION);
        book(book -> check(!book.noteChoice.getOverlay().isShowing() && book.popover.isOpen(), "Escape closed the wrong note"));
        clickIn(book -> book.noteName, .9, .5);
        type("c");
        book(book -> check(book.name.equals("abc"), "The field on the outer note does not work any more: " + book.name));
        clickIn(book -> book.noteChoice, .5, .5);
        context.waitTicks(ANIMATION);
        click(380, 210);
        book(book -> check(!book.noteChoice.getOverlay().isOpen() && book.popover.isOpen(), "A click next to both closed the wrong note"));
        context.waitTicks(ANIMATION);
        clickIn(book -> book.noteChoice, .5, .5);
        context.waitTicks(ANIMATION);
        clickIn(book -> book.noteChoice.getOverlay(), .5, .84);
        book(book -> check(book.choice.equals("c") && book.popover.isOpen(), "Chosen: " + book.choice));
        context.waitTicks(ANIMATION);

        // The note grows with its content.
        int before = context.computeOnClient(client -> ((WidgetBook) client.gui.screen()).popover.getArea().h());
        book(book -> book.note = "a\nb\nc\nd\ne");
        context.waitTicks(2);
        book(book -> check(book.popover.getArea().h() == before + 20, "Height: " + before + ", then " + book.popover.getArea().h()));

        // Somebody closes the outer one while the inner one is open.
        clickIn(book -> book.noteChoice, .5, .5);
        context.waitTicks(ANIMATION);
        book(book -> book.popover.close());
        context.waitTicks(ANIMATION);
        book(book -> check(!book.popover.isShowing(), "Still there"));
        type("x");
        book(book -> check(book.name.equals("abc"), "Typed into a closed note: " + book.name));
        click(20, 38);
        context.waitTicks(ANIMATION);
        book(book -> check(book.popover.isOpen() && !book.noteChoice.getOverlay().isShowing(), "The inner note opened again on its own"));
    }

    private void pickersOnAPage() {
        open(3);
        clickIn(book -> book.colorPicker, .42, .001);
        book(book -> check(book.color != 0x3366cc && (book.color & 0xff) == 0xff, "Color: " + Integer.toHexString(book.color)));
        type("diamond_sword");
        context.waitTick();
        context.takeScreenshot("pickers");
        book(book -> check(book.itemPicker.getFound().equals(List.of(Items.DIAMOND_SWORD)), "Found: " + book.itemPicker.getFound()));
        click(214, 60);
        book(book -> check(book.chosen == Items.DIAMOND_SWORD, "Chosen: " + book.chosen));
    }

    private void smallWidgets() {
        open(4);
        clickIn(book -> book.smallNumber, .95, .5);
        book(book -> check(book.small == 101, "Plus: " + book.small));
        context.getInput().holdKey(InputConstants.KEY_LSHIFT);
        clickIn(book -> book.smallNumber, .95, .5);
        book(book -> check(book.small == 165, "Plus with shift: " + book.small));
        clickIn(book -> book.smallNumber, .05, .5);
        context.waitTicks(ANIMATION);
        clickIn(book -> book.smallNumber, .05, .5);
        context.getInput().releaseKey(InputConstants.KEY_LSHIFT);
        book(book -> check(book.small == 37, "Minus with shift: " + book.small));

        clickIn(book -> book.sheetOpener, .5, .5);
        context.waitTicks(ANIMATION);
        book(book -> {
            Area area = book.sheetOpener.getOverlay().getArea();
            check(area.h() == 3 * 28 && Math.abs(area.getCenterX() - 102) <= 1, "Sheet with two lines: " + area);
        });
        context.takeScreenshot("small-sheet");
        clickIn(book -> book.sheetOpener.getOverlay(), .5, .9);
        context.waitTicks(ANIMATION);
        book(book -> check(book.sheet.equals("c") && !book.sheetOpener.getOverlay().isOpen(), "Chosen: " + book.sheet));

        clickIn(book -> book.asker, .5, .5);
        context.waitTicks(ANIMATION);
        clickIn(book -> book.asker.getOverlay(), .75, .85);
        context.waitTicks(ANIMATION);
        book(book -> check(book.asked == 1 && !book.asker.getOverlay().isOpen(), "Asked: " + book.asked));

        var opener = context.computeOnClient(client -> ((WidgetBook) client.gui.screen()).asker.getArea());
        click(opener.x() + opener.w() + 12, opener.getCenterY());
        context.waitTicks(ANIMATION);
        book(book -> check(book.adder.getArea().equals(new Area(206, 26, 176, 178)), "Not at its place: " + book.adder.getArea()));
        context.takeScreenshot("small-adder");
        type("diamond_sword");
        context.waitTick();
        click(222, 62);
        context.waitTicks(ANIMATION);
        book(book -> check(book.added == Items.DIAMOND_SWORD && book.getFocused() == book.smallNumber.getField().box(), "Added: " + book.added + ", focus: " + book.getFocused()));
        type("12");
        context.getInput().pressKey(InputConstants.KEY_RETURN);
        context.waitTick();
        book(book -> check(book.small == 12, "Typed: " + book.small));
        context.takeScreenshot("small");
    }

    private void xml() {
        context.setScreen(ExampleBook::new);
        context.waitTick();
        tab(4);
        context.waitTick();
        example(book -> check(book.chests.getCount() == 5, "Chests: " + book.chests.getCount()));
        type("ba");
        example(book -> check(book.chests.getCount() == 2, "Found: " + book.chests.getFound()));
        click(260, 90);
        example(book -> check(book.chests.selected != null && book.chests.selected.name().equals("Barn"), "Selected: " + book.chests.selected));
        context.waitTick();
        click(370, 196);
        example(book -> check(book.chests.selected.amount() == 0, "Not emptied: " + book.chests.selected));
        click(100, 40);
        example(book -> check(!book.settings.throughWalls, "The switch did not turn off"));
        click(100, 64);
        context.waitTicks(ANIMATION);
        click(170, 104);
        example(book -> check(book.settings.mode == SettingsModel.Mode.ALL, "Mode: " + book.settings.mode));
        context.waitTicks(ANIMATION);
        // The slider is gone, so the color is there now.
        click(100, 88);
        context.waitTicks(ANIMATION);
        context.takeScreenshot("xml-color");
        context.getInput().pressKey(InputConstants.KEY_ESCAPE);
        context.waitTicks(ANIMATION);
        for (String page : List.of("missing", "broken")) {
            context.setScreen(() -> new PlainXmlBook(page));
            context.waitTicks(2);
            context.takeScreenshot("xml-" + page);
        }
        reloading();
    }

    /** What the player did stays in the model, and the widgets are new. */
    private void reloading() {
        context.setScreen(ExampleBook::new);
        context.waitTick();
        tab(4);
        example(book -> book.settings.throughWalls = false);
        context.waitTick();
        context.runOnClient(client -> Reloads.count++);
        context.waitTick();
        click(100, 40);
        example(book -> check(book.settings.throughWalls, "The page does not work after loading it again"));
    }

    private void changingPage() {
        var model = new ChangingModel();
        var page = XmlPage.left(Identifier.fromNamespaceAndPath("bookbinder-gametest", "changing"), model);
        context.setScreen(() -> new PlainXmlBook(page));
        context.waitTick();
        int before = widthOf(page, "delete");
        context.runOnClient(client -> model.label = "a much longer text");
        check(widthOf(page, "delete") > before, "The button still has its first text");

        clickIn(page, "open");
        context.waitTicks(ANIMATION);
        check(widthOf(page, "note") >= 100, "No room for the list on the note: " + widthOf(page, "note"));
        context.runOnClient(client -> model.canOpen = false);
        context.waitTicks(ANIMATION);
        context.runOnClient(client -> model.canOpen = true);
        context.waitTicks(ANIMATION);
        check(!context.computeOnClient(client -> page.find("note", Popover.class).orElseThrow().isShowing()), "The note came back together with its button");

        type("ab");
        context.runOnClient(client -> Reloads.count++);
        context.waitTicks(2);
        type("c");
        check(model.query.getText().equals("abc"), "After loading it again: " + model.query.getText());

        // Built late, so it could not be found while loading.
        context.runOnClient(client -> {
            model.lines = 0;
            model.names.add("a");
        });
        context.waitTicks(2);
        check(context.computeOnClient(client -> page.find("open", BookWidget.class).isEmpty()), "The mistake is not shown");
        context.takeScreenshot("xml-late");
    }

    /** Fields get their text before they know how wide they are. */
    private void showsWholeText() {
        context.runOnClient(client -> {
            var input = new TextInput(Component.literal("Title"), () -> "Shopping list", text -> {});
            input.setArea(new Area(0, 0, 150, 16));
            var box = (EditBox) input.getField().box();
            box.onClick(new MouseButtonEvent(box.getX(), box.getY(), new MouseButtonInfo(0, 0)), false);
            check(box.getCursorPosition() == 0, "The text starts at letter " + box.getCursorPosition());

            box.moveCursorToEnd(false);
            box.setHighlightPos(9);
            input.setArea(new Area(0, 0, 100, 16));
            input.getField();
            check(box.getHighlighted().equals("list") && box.getCursorPosition() == 13, "The selection is " + box.getHighlighted());
        });
    }

    /** Tiles and lists made of small widgets, like the search page of a storage book. */
    private void tiles() {
        for (Design design : Design.values()) {
            context.runOnClient(client -> Config.get().setDesign(design));
            String name = design.name().toLowerCase(Locale.ROOT);
            context.setScreen(() -> null);
            context.waitTick();
            context.getInput().pressKey(InputConstants.KEY_N);
            context.waitTicks(2);
            var book = context.computeOnClient(client -> (StockBook) client.gui.screen());
            var model = book.model;
            // The second tile in the second row.
            Area grid = context.computeOnClient(client -> book.left.find("grid", BookWidget.class).orElseThrow().getArea());
            click(grid.x() + 42, grid.y() + 44);
            check(model.getSelected() == model.getFound().get(7), "Selected: " + model.getSelected());
            // A place in the second world.
            click(260, 150);
            check(model.place.name().equals("Barrel"), "Place: " + model.place);
            click(350, 196);
            check(model.marked == model.place, "Not highlighted: " + model.marked);
            context.waitTicks(2);
            context.takeScreenshot("tiles-" + name);
            type("st");
            context.waitTicks(2);
            click(grid.x() + 42, grid.y() + 48);
            check(model.getSelected() == model.getFound().get(1), "Selected in the list: " + model.getSelected());
            context.takeScreenshot("tiles-list-" + name);
            type("xyz");
            context.waitTicks(2);
            check(model.getSelected() == null, "Still selected: " + model.getSelected());
            context.takeScreenshot("tiles-empty-" + name);
            tab(1);
            context.waitTicks(2);
            context.takeScreenshot("table-" + name);
            // Turned on in the order of the page, all of them but the line below the titles are off.
            for (int row : new int[] {0, 2, 3}) click(300, 38 + row * 24);
            check(model.frame && model.headerLine && model.rowLines && model.columnLines, "Lines: " + model.frame + model.headerLine + model.rowLines + model.columnLines);
            // The title of the names, then the first row.
            click(80, 37);
            click(80, 60);
            var first = model.getRows().stream().map(it -> it.name()).min(String.CASE_INSENSITIVE_ORDER).orElseThrow();
            check(model.selectedRow != null && model.selectedRow.name().equals(first), "Selected in the table: " + model.selectedRow + " instead of " + first);
            context.waitTicks(ANIMATION);
            context.takeScreenshot("table-lines-" + name);
        }
        context.runOnClient(client -> Config.get().setDesign(Design.LIGHT));
    }

    private int widthOf(XmlPage page, String name) {
        return context.computeOnClient(client -> page.find(name, BookWidget.class).map(it -> it instanceof Popover ? it.getArea().w() : it.getContentWidth()).orElseThrow());
    }

    private void clickIn(XmlPage page, String name) {
        Area area = context.computeOnClient(client -> page.find(name, BookWidget.class).orElseThrow().getArea());
        click(area.getCenterX(), area.getCenterY());
    }

    /** Less room for a text must not change it before the player does. */
    private void shorterTexts() {
        open(2);
        book(book -> {
            book.name = "x".repeat(300);
            var input = new TextInput(WidgetBook.text("Name"), () -> book.name, value -> book.name = value);
            input.setMaxLength(400);
            check(input.getText().length() == 300, "Only a part of the text: " + input.getText().length());
            input.setMaxLength(8);
            check(input.getText().length() == 8 && book.name.length() == 300, "The field shortened the value: " + book.name.length());
            book.note = "m\n".repeat(20);
            var area = new TextArea(WidgetBook.text("Note"), () -> book.note, value -> book.note = value);
            int before = area.getContentHeight(100);
            area.setMaxLength(3);
            check(area.getContentHeight(100) < before && book.note.length() == 40, "Lines of the longer text: " + area.getContentHeight(100) + ", value: " + book.note.length());
        });
    }

    private void pickerThatMoves() {
        open(3);
        book(book -> {
            int[] color = {0xff0000};
            var picker = new ColorPicker(WidgetBook.text("Color"), () -> color[0], value -> color[0] = value);
            picker.setArea(new Area(0, 0, 118, 98));
            picker.click(1, 1, false);
            picker.setArea(new Area(0, 50, 118, 98));
            picker.drag(98, 51);
            check(color[0] == 0xff0000 || color[0] == 0xffffff, "Color: " + Integer.toHexString(color[0]));
            picker.drag(98, 124);
            check(color[0] == 0, "Not in the field any more: " + Integer.toHexString(color[0]));
        });
    }

    private void example(Consumer<ExampleBook> action) {
        context.runOnClient(client -> action.accept((ExampleBook) client.gui.screen()));
    }

    private static final class PlainXmlBook extends BookbinderScreen {
        private final BookPage page;

        private PlainXmlBook(String page) {
            this(XmlPage.left(Identifier.fromNamespaceAndPath("bookbinder-gametest", page), new SettingsModel()));
        }

        private PlainXmlBook(BookPage page) {
            super(Component.empty());
            this.page = page;
        }

        @Override
        protected List<BookTab> tabs() {
            return List.of(new BookTab(Identifier.fromNamespaceAndPath("bookbinder-gametest", "xml"), Component.empty(), () -> ItemStack.EMPTY, page, BookPage.EMPTY));
        }
    }

    private void screenshots() {
        for (Design design : Design.values()) {
            context.runOnClient(client -> Config.get().setDesign(design));
            String name = design.name().toLowerCase(Locale.ROOT);
            context.setScreen(ExampleBook::new);
            point(100, 148);
            context.waitTicks(ANIMATION);
            context.takeScreenshot("input-" + name);
            click(100, 90);
            context.waitTicks(ANIMATION);
            context.takeScreenshot("choice-" + name);
            click(300, 200);
            context.waitTicks(ANIMATION);
            tab(1);
            type("ch");
            point(100, 130);
            context.getInput().scroll(-1);
            point(300, 100);
            context.getInput().scroll(-2);
            context.waitTicks(ANIMATION);
            context.takeScreenshot("lists-" + name);
            click(182, 37);
            context.waitTicks(ANIMATION);
            context.takeScreenshot("sort-" + name);
            click(300, 210);
            context.waitTicks(ANIMATION);
            tab(2);
            click(44, 70);
            for (int i = 0; i < 3; i++) click(58, 124);
            context.waitTicks(16);
            context.takeScreenshot("display-" + name);
            tab(4);
            click(300, 108);
            context.waitTicks(16);
            context.takeScreenshot("xml-" + name);
            tab(5);
            click(300, 90);
            point(100, 90);
            context.waitTicks(2);
            context.takeScreenshot("text-" + name);
        }
        context.runOnClient(client -> Config.get().setDesign(Design.LIGHT));
    }

    private void open(int tab) {
        context.setScreen(WidgetBook::new);
        context.waitTick();
        if (tab > 0) tab(tab);
    }

    private void tab(int index) {
        Area area = BookLayout.tab(TabSide.LEFT, index);
        click(area.getCenterX(), area.getCenterY());
    }

    private void book(Consumer<WidgetBook> action) {
        context.runOnClient(client -> action.accept((WidgetBook) client.gui.screen()));
    }

    private void type(String text) {
        context.getInput().typeChars(text);
        context.waitTick();
    }

    private interface Find {
        BookWidget in(WidgetBook book);
    }

    /** Clicks a part of a widget, both from 0 to 1. */
    private void clickIn(Find find, double x, double y) {
        double[] position = inside(find, x, y);
        click(position[0], position[1]);
    }

    private void drag(Find find, double fromX, double fromY, double toX, double toY) {
        double[] from = inside(find, fromX, fromY);
        double[] to = inside(find, toX, toY);
        point(from[0], from[1]);
        context.getInput().holdMouse(LEFT);
        context.waitTick();
        point(to[0], to[1]);
        context.getInput().releaseMouse(LEFT);
        context.waitTick();
    }

    private double[] inside(Find find, double x, double y) {
        return context.computeOnClient(client -> {
            Area area = find.in((WidgetBook) client.gui.screen()).getArea();
            return new double[] {area.x() + area.w() * x, area.y() + area.h() * y};
        });
    }

    private void point(double x, double y) {
        double[] position = context.computeOnClient(client -> {
            var book = (BookbinderScreen) client.gui.screen();
            int scale = client.getWindow().getGuiScale();
            return new double[] {Math.clamp(book.screenX(x) * scale, 0, client.getWindow().getScreenWidth() - 1), Math.clamp(book.screenY(y) * scale, 0, client.getWindow().getScreenHeight() - 1)};
        });
        context.getInput().setCursorPos(position[0], position[1]);
        context.waitTick();
    }

    private void click(double x, double y) {
        point(x, y);
        context.getInput().pressMouse(LEFT);
        context.waitTick();
    }

    private void window(int width, int height, int guiScale) {
        context.getInput().resizeWindow(width, height);
        context.runOnClient(client -> {
            client.options.guiScale().set(guiScale);
            client.resizeGui();
        });
        context.waitTick();
    }
}
