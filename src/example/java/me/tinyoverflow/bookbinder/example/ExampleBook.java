package me.tinyoverflow.bookbinder.example;

import me.tinyoverflow.bookbinder.api.Area;
import me.tinyoverflow.bookbinder.api.BookField;
import me.tinyoverflow.bookbinder.api.BookPage;
import me.tinyoverflow.bookbinder.api.BookTab;
import me.tinyoverflow.bookbinder.api.BookbinderScreen;
import me.tinyoverflow.bookbinder.api.ButtonStyle;
import me.tinyoverflow.bookbinder.api.Pen;
import me.tinyoverflow.bookbinder.api.ScrollArea;
import me.tinyoverflow.bookbinder.api.SkinColors;
import java.util.List;
import java.util.stream.IntStream;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * A book with three tabs that uses every building block. Copy what you need.
 * Everything is measured in book coordinates: the book is 396 wide and 220 high, the fold is at 198.
 */
public class ExampleBook extends BookbinderScreen {
    static final int ROW = 11;

    private final DemoList list = new DemoList();
    private final DemoBlocks blocks = new DemoBlocks();
    private final NotesPage notes = new NotesPage();
    private final ToastsPage toasts = new ToastsPage();

    // Your own state survives when the window is resized, the text fields themselves are created again.
    private String query = "";
    private String note = "";
    private int selected = -1;
    private int clicks;
    private EditBox search;
    private EditBox noteBox;

    public ExampleBook() {
        super(Component.literal("Example"));
    }

    @Override
    protected List<BookTab> tabs() {
        return List.of(
            new BookTab(id("demo"), Component.literal("Demo"), () -> new ItemStack(Items.SPYGLASS), list, blocks),
            new BookTab(id("notes"), Component.literal("Notes"), () -> new ItemStack(Items.WRITABLE_BOOK), BookPage.EMPTY, notes),
            new BookTab(id("toasts"), Component.literal("Toasts"), () -> new ItemStack(Items.BELL), BookPage.EMPTY, toasts));
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath("bookbinder-example", path);
    }

    @Override
    protected void initBook() {
        search = field(56, 31, 130, query);
        search.setResponder(text -> {
            query = text;
            list.scroll.reset();
        });
        // A home field has the focus whenever its tab is open, so the player can type right away.
        addField(new BookField(search, new Area(54, 28, 134, 14), () -> getTab().left() == list, true));

        noteBox = field(210, 44, 168, note);
        noteBox.setResponder(text -> note = text);
        // The area to click is larger than the line of text.
        addField(new BookField(noteBox, NotesPage.FIELD, () -> getTab().right() == notes, false));
    }

    private EditBox field(int x, int y, int width, String text) {
        var box = new EditBox(font, x, y, width, 10, Component.empty());
        box.setBordered(false);
        box.setMaxLength(64);
        box.setValue(text);
        return box;
    }

    private static void drawField(Pen pen, EditBox box, Area area, String hint, float delta) {
        var skin = pen.getSkin();
        skin.searchField(pen.getGraphics(), area.x(), area.y(), area.w(), area.h());
        box.setTextColor(skin.getField().color());
        box.setTextShadow(skin.getField().shadow());
        if (box.getValue().isEmpty()) pen.text(hint, box.getX() + 4, box.getY(), skin.getFieldHint());
        box.extractRenderState(pen.getGraphics(), (int) pen.getMouseX(), (int) pen.getMouseY(), delta);
    }

    public String getQuery() { return query; }
    public String getNote() { return note; }
    public int getSelected() { return selected; }
    public int getClicks() { return clicks; }
    public ScrollArea getListScroll() { return list.scroll; }
    public ScrollArea getBlockScroll() { return blocks.scroll; }

    /** A list that scrolls. */
    private final class DemoList implements BookPage {
        private final ScrollArea scroll = new ScrollArea(new Area(16, 48, 166, 154), 184);

        private List<Integer> rows() {
            return IntStream.rangeClosed(1, 40).filter(row -> ("Row " + row).contains(query)).boxed().toList();
        }

        @Override
        public void draw(Pen pen, float delta) {
            SkinColors colors = pen.getSkin().getPage();
            pen.heading("Demo", 101);
            pen.text("Search", 16, 31, colors.muted(), colors.shadow());
            drawField(pen, search, new Area(54, 28, 134, 14), "Row …", delta);

            var rows = rows();
            var view = scroll.getView();
            scroll.setContent(rows.size() * ROW);
            pen.clip(view, () -> {
                for (int i = 0; i < rows.size(); i++) {
                    int y = view.y() + i * ROW - scroll.getOffset();
                    if (rows.get(i) == selected) pen.getSkin().selection(pen.getGraphics(), view.x(), y, view.w(), ROW, false);
                    pen.text("Row " + rows.get(i), view.x() + 3, y + 2, colors.text(), colors.shadow());
                    pen.leader(view.x() + 50, view.x() + 140, y + 8);
                    pen.textRight(String.valueOf(rows.get(i) * 64), view.x() + 162, y + 2, colors.number(), colors.shadow());
                }
            });
            scroll.draw(pen);
        }

        @Override
        public boolean click(double x, double y, boolean doubleClick) {
            if (!scroll.getView().contains(x, y)) return false;
            int row = ((int) y - scroll.getView().y() + scroll.getOffset()) / ROW;
            if (row >= rows().size()) return false;
            selected = rows().get(row);
            return true;
        }

        @Override
        public List<ScrollArea> scrolls() {
            return List.of(scroll);
        }
    }

    /** Heading, text, buttons, slots and a second scroll area. */
    private final class DemoBlocks implements BookPage {
        private static final Area NORMAL = new Area(210, 185, 84, 17);
        private static final Area PRIMARY = new Area(298, 185, 84, 17);
        private final ScrollArea scroll = new ScrollArea(new Area(210, 100, 166, 60), 378);

        @Override
        public void draw(Pen pen, float delta) {
            var skin = pen.getSkin();
            pen.heading("Blocks", 296);
            pen.paragraph("Long text is broken into lines, and what does not fit is shortened. This page shows the other building blocks.",
                210, 30, skin.getPage().text(), 3);

            var item = new ItemStack(Items.QUARTZ);
            for (int i = 0; i < 3; i++) {
                var slot = new Area(210 + i * 20, 66, 18, 18);
                skin.slot(pen.getGraphics(), slot.x(), slot.y(), i == 1);
                pen.getGraphics().fakeItem(item, slot.x() + 1, slot.y() + 1);
                if (pen.hovers(slot)) pen.setTooltip(List.of(item.getHoverName()));
            }

            var view = scroll.getView();
            var colors = skin.getList();
            skin.listPanel(pen.getGraphics(), view.x() - 4, view.y() - 4, view.w() + 4, view.h() + 8);
            scroll.setContent(12 * ROW);
            pen.clip(view, () -> {
                for (int i = 0; i < 12; i++) pen.text("Entry " + (i + 1), view.x() + 3, view.y() + i * ROW - scroll.getOffset() + 2, colors.text(), colors.shadow());
            });
            scroll.draw(pen);

            pen.button(NORMAL, "Normal");
            pen.button(PRIMARY, "Primary", ButtonStyle.PRIMARY, clicks < 3);
        }

        @Override
        public boolean click(double x, double y, boolean doubleClick) {
            if (!NORMAL.contains(x, y) && !PRIMARY.contains(x, y)) return false;
            clicks++;
            return true;
        }

        @Override
        public List<ScrollArea> scrolls() {
            return List.of(scroll);
        }
    }

    /** A text field that only gets the focus when it is clicked. */
    private final class NotesPage implements BookPage {
        private static final Area FIELD = new Area(206, 38, 176, 18);

        @Override
        public void draw(Pen pen, float delta) {
            pen.heading("Notes", 296);
            drawField(pen, noteBox, FIELD, "Click to write", delta);
        }
    }
}
