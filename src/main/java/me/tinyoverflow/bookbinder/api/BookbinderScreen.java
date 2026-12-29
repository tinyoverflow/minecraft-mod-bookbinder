package me.tinyoverflow.bookbinder.api;

import com.mojang.blaze3d.platform.InputConstants;
import me.tinyoverflow.bookbinder.api.settings.BookbinderSettings;
import me.tinyoverflow.bookbinder.internal.AreaBox;
import me.tinyoverflow.bookbinder.internal.BookLayout;
import me.tinyoverflow.bookbinder.internal.BookPlace;
import me.tinyoverflow.bookbinder.internal.Config;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import me.tinyoverflow.bookbinder.api.widget.BookOverlay;
import me.tinyoverflow.bookbinder.api.widget.BookWidget;
import me.tinyoverflow.bookbinder.api.widget.ContextMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;

/**
 * An open book with tabs at one edge, at the left if the player did not change it.
 * Pages use book coordinates: the origin is the top left corner of the cover, the book is 396 wide and the fold is at 198.
 * It is between 220 and 320 high, depending on the window, see {@link #getBookHeight}. On small windows the whole book shrinks.
 */
public abstract class BookbinderScreen extends Screen {
    private static final int FOLD = BookLayout.WIDTH / 2;
    private static final int SCROLL_STEP = 22;
    private static final int REVEALED_AROUND = 4;

    /** Out of reach for everything below something that has opened. */
    private static final double NOWHERE = -9999;

    private final List<BookField> fields = new ArrayList<>();
    /** Text fields of the widgets that are part of this screen right now. */
    private final List<AbstractWidget> widgetBoxes = new ArrayList<>();
    private List<BookTab> tabs = List.of();
    private TabStrip strip;
    private BookTab tab;
    private boolean shown;
    private float scale = 1;
    private float originX;
    private float originY;

    /** What looks out from behind the book. */
    private final NoteStack note = new NoteStack();
    /** How high the player allows it to be. */
    private int highest;
    /** Decided when the book opens, so it never moves afterwards. */
    private boolean hasNote;

    /** The field in which the mouse was pressed. Dragging selects text in it, even next to the field. */
    private AbstractWidget marking;

    /** The widget in which the mouse was pressed. */
    private BookWidget held;

    /** What has opened above the pages, each one from inside of the one before. The last one gets all input. */
    private final List<BookOverlay> overlays = new ArrayList<>();
    /** What had the focus when each of them opened. */
    private final List<GuiEventListener> focusedBelow = new ArrayList<>();

    /** Index of the field that has to get its focus back after the window was resized. */
    private int focusedBefore = -1;
    /** Null if nobody asked. */
    private BookWidget wantsFocus;

    protected BookbinderScreen(Component title) {
        super(title);
    }

    /** Tabs with different ids, at least one. Called once, when the book needs them for the first time. The first one is open at the beginning. */
    protected abstract List<BookTab> tabs();

    /** Creates the text fields. Called again when the window is resized, so keep their texts yourself. */
    protected void initBook() {}

    /**
     * Name of this book, its namespace is the id of your mod. With it, players can hide tabs and change their order,
     * if {@link BookbinderMod#getBooks} names the book too. If your mod has settings, a tab at the end leads to them.
     * Null if you do not want that.
     */
    protected Identifier getBookId() {
        return null;
    }

    protected final void addField(BookField field) {
        fields.add(field);
        addWidget(field.box());
    }

    public final BookTab getTab() {
        loadTabs();
        return tab;
    }

    /**
     * Opens the tab of this book that has the same id. Can be called before the book is on the screen.
     *
     * @throws IllegalArgumentException if the book has no such tab
     */
    public final void openTab(BookTab tab) {
        loadTabs();
        BookTab before = this.tab;
        this.tab = tabs.stream().filter(it -> it.id().equals(tab.id())).findFirst()
            .orElseThrow(() -> new IllegalArgumentException("The book has no tab " + tab.id()));
        if (!shown) return;
        strip.reveal(this.tab);
        letGo();
        for (var part : parts(before)) if (part.widget.getOverlay() != null) part.widget.getOverlay().hide();
        tabOpened(this.tab);
        updateFields();
        focusHome();
    }

    private static BookNote<?> noteOf(BookTab tab) {
        return tab.left().getNote() != null ? tab.left().getNote() : tab.right().getNote();
    }

    private void loadTabs() {
        if (tab != null) return;
        List<BookTab> all = List.copyOf(tabs());
        if (all.isEmpty()) throw new IllegalArgumentException("A book needs at least one tab");
        if (all.stream().map(BookTab::id).distinct().count() < all.size()) throw new IllegalArgumentException("Two tabs have the same id: " + all.stream().map(BookTab::id).toList());
        tabs = all;
        strip = new TabStrip(all);
        arrangeTabs();
        tab = strip.getVisible().getFirst();
    }

    private void arrangeTabs() {
        Identifier id = getBookId();
        strip.arrange(Config.get().tabOrder(id == null ? null : id.toString()), Config.get().tabSide(), hasSettings(), id == null ? null : id.getNamespace());
    }

    private boolean hasSettings() {
        return getBookId() != null && BookbinderSettings.has(getBookId().getNamespace());
    }

    /** Called for every tab that opens, including the first one. The fields exist, but are not visible yet. */
    protected void tabOpened(BookTab tab) {}

    /** Handles a click on the pages. Override it to react to clicks on both of them. */
    protected boolean clickPages(double x, double y, boolean doubleClick) {
        return tab.left().click(x, y, doubleClick) || tab.right().click(x, y, doubleClick);
    }

    /** Converts book coordinates to screen coordinates. */
    public final double screenX(double bookX) {
        return originX + bookX * scale;
    }

    public final double screenY(double bookY) {
        return originY + bookY * scale;
    }

    private double bookX(double screenX) {
        return (screenX - originX) / scale;
    }

    private double bookY(double screenY) {
        return (screenY - originY) / scale;
    }

    protected final void clickSound() {
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1f));
    }

    /** Where the tab for the settings can be clicked. Null if the book has none. */
    public final Area getSettingsTabArea() {
        loadTabs();
        return strip.getSettingsArea();
    }

    /** Where a tab can be clicked. Null if the player has hidden it, or if it is on another page of the tabs. */
    public final Area getTabArea(Identifier id) {
        loadTabs();
        return tabs.stream().filter(it -> it.id().equals(id)).findFirst().map(strip::getArea).orElse(null);
    }

    @Override
    protected final void init() {
        loadTabs();
        letGo();
        // The player may have changed it since the last time. A tab that was hidden already has been opened by the mod, so it stays.
        boolean visible = strip.getVisible().contains(tab);
        arrangeTabs();
        boolean opens = !shown;
        if (shown && visible && !strip.getVisible().contains(tab)) {
            for (var part : parts(tab)) if (part.widget.getOverlay() != null) part.widget.getOverlay().hide();
            tab = strip.getVisible().getFirst();
            opens = true;
        }
        strip.reveal(tab);
        if (!shown) hasNote = tabs.stream().anyMatch(it -> noteOf(it) != null);
        place();
        fields.clear();
        widgetBoxes.clear();
        initBook();
        shown = true;
        if (opens) tabOpened(tab);
        updateFields();
    }

    private void place() {
        int guiScale = minecraft.getWindow().getGuiScale();
        highest = Config.get().bookHeight().getHighest();
        BookPlace place = BookPlace.of(width, height, guiScale, hasNote, strip.isNeeded() ? Config.get().tabSide() : null, highest);
        scale = place.scale();
        originX = place.x();
        originY = place.y();
        BookLayout.setHeight(place.height());
        int left = (int) Math.ceil(bookX(0));
        int top = (int) Math.ceil(bookY(0));
        BookLayout.setScreen(new Area(left, top, (int) bookX(width) - left, (int) bookY(height) - top));
        note.place(place.noteWidth(), place.noteLeft(), scale * guiScale);
    }

    /** Height of the open book, from 220 to 320. Only needed for pages that place everything themselves, it can change at any time. */
    public static int getBookHeight() {
        return BookLayout.height();
    }

    /** Everything that can be seen, in the coordinates of the open book. Something above the pages may be larger than the book, but not larger than this. */
    public static Area getVisibleArea() {
        return BookLayout.screen();
    }

    @Override
    protected void rebuildWidgets() {
        focusedBefore = -1;
        var usable = usableFields();
        for (int i = 0; i < usable.size(); i++) if (usable.get(i).box() == getFocused()) focusedBefore = i;
        super.rebuildWidgets();
        focusedBefore = -1;
    }

    @Override
    protected void setInitialFocus() {
        var usable = usableFields();
        if (focusedBefore >= 0 && focusedBefore < usable.size() && usable.get(focusedBefore).box().visible) {
            setFocused(usable.get(focusedBefore).box());
        } else {
            focusHome();
        }
    }

    @Override
    public void removed() {
        letGo();
        clearFocus();
        super.removed();
        closed();
    }

    /** The book is gone from the screen, however that happened. The place to save, a number typed last already counts. */
    protected void closed() {}

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    /**
     * Puts the cursor into the field of a widget, for example after the player has added something. If something is open above the page,
     * or the widget is not there yet, it waits until the next frame that has it.
     */
    public final void focus(BookWidget widget) {
        wantsFocus = widget;
    }

    private void giveFocus() {
        if (wantsFocus == null) return;
        BookField field = wantsFocus.getField();
        if (field == null || !field.box().visible || usableFields().stream().noneMatch(it -> it.box() == field.box())) return;
        setFocused(field.box());
        wantsFocus = null;
    }

    /** Hidden fields must not get any input. */
    private void updateFields() {
        if (hasNote) note.update(noteOf(tab), tabs.indexOf(tab));
        boolean lost = false;
        for (BookField field : fields) {
            field.box().visible = field.visible().getAsBoolean();
            if (field.box().visible || getFocused() != field.box()) continue;
            clearFocus();
            lost = true;
        }
        List<BookOverlay> now = showing().stream().filter(BookOverlay::isOpen).toList();
        int same = 0;
        while (same < now.size() && same < overlays.size() && now.get(same) == overlays.get(same)) same++;
        boolean changed = same < now.size() || same < overlays.size();
        GuiEventListener back = same < overlays.size() ? focusedBelow.get(same) : getFocused();
        // If its button is gone, a note must not come back together with it.
        for (BookOverlay gone : overlays.subList(same, overlays.size())) if (gone.isOpen()) gone.hide();
        overlays.subList(same, overlays.size()).clear();
        focusedBelow.subList(same, focusedBelow.size()).clear();
        for (BookOverlay opened : now.subList(same, now.size())) {
            overlays.add(opened);
            focusedBelow.add(focusedBelow.size() == same ? back : null);
        }
        List<AbstractWidget> boxes = widgetFields().stream().map(BookField::box).toList();
        for (AbstractWidget box : List.copyOf(widgetBoxes)) {
            if (boxes.contains(box)) continue;
            if (getFocused() == box) {
                clearFocus();
                lost = true;
            }
            removeWidget(box);
            widgetBoxes.remove(box);
        }
        boolean added = false;
        for (AbstractWidget box : boxes) {
            if (widgetBoxes.contains(box)) continue;
            added = true;
            addWidget(box);
            widgetBoxes.add(box);
        }
        if (!changed) {
            // Something new to type into, for example because the page has changed.
            if (lost || added && getFocused() == null) focusHome();
            return;
        }
        if (now.size() == same && usableFields().stream().anyMatch(it -> it.box() == back && it.box().visible)) setFocused(back);
        else focusHome();
    }

    /** A widget and the part of the book in which it is visible. */
    private record Part(BookWidget widget, Area clip) {}

    private List<Part> parts(BookTab tab) {
        var all = new ArrayList<Part>();
        var book = new Area(0, 0, BookLayout.WIDTH, BookLayout.height());
        for (BookWidget widget : tab.left().widgets()) collect(widget, book, all);
        for (BookWidget widget : tab.right().widgets()) collect(widget, book, all);
        if (tab == this.tab) all.addAll(noteParts());
        return all;
    }

    private List<Part> noteParts() {
        var all = new ArrayList<Part>();
        for (BookWidget widget : note.widgets()) collect(widget, note.getPaper(), all);
        return all;
    }

    private static void collect(BookWidget widget, Area clip, List<Part> all) {
        if (!widget.isVisible()) return;
        all.add(new Part(widget, clip));
        for (BookWidget child : widget.getChildren()) collect(child, clip.intersect(widget.getArea()), all);
    }

    /** Everything that gets input at the moment. */
    private List<Part> activeParts() {
        return overlays.isEmpty() ? parts(tab) : parts(overlays.getLast());
    }

    private static List<Part> parts(BookOverlay overlay) {
        var all = new ArrayList<Part>();
        collect(overlay, overlay.getArea(), all);
        return all;
    }

    /** What is visible above the pages, also while it is closing. Only something that is open can have opened the next one. */
    private List<BookOverlay> showing() {
        var all = new ArrayList<BookOverlay>();
        List<Part> below = parts(tab);
        while (true) {
            BookOverlay next = null;
            for (Part part : below) {
                BookOverlay found = part.widget.getOverlay();
                if (found != null && found.isShowing() && (next == null || found.isOpen() && !next.isOpen())) next = found;
            }
            if (next == null) return all;
            all.add(next);
            if (!next.isOpen()) return all;
            below = parts(next);
        }
    }

    private List<BookField> widgetFields() {
        return fieldsOf(activeParts());
    }

    private static List<BookField> fieldsOf(List<Part> parts) {
        var all = new ArrayList<BookField>();
        for (Part part : parts) {
            BookField field = part.widget.getField();
            if (field != null && field.visible().getAsBoolean()) all.add(new BookField(field.box(), field.area().intersect(part.clip), field.visible(), field.home()));
        }
        return all;
    }

    private List<BookField> usableFields() {
        var all = new ArrayList<BookField>();
        if (overlays.isEmpty()) all.addAll(fields);
        all.addAll(widgetFields());
        return all;
    }

    private void focusHome() {
        for (BookField field : usableFields()) {
            if (!field.home() || !field.box().visible) continue;
            if (getFocused() != field.box()) setFocused(field.box());
            return;
        }
        clearFocus();
    }

    private List<ScrollArea> scrolls() {
        var all = new ArrayList<ScrollArea>();
        for (Part part : activeParts()) if (part.widget.getScroll() != null) all.add(part.widget.getScroll());
        if (!overlays.isEmpty()) return all;
        all.addAll(tab.left().scrolls());
        all.addAll(tab.right().scrolls());
        return all;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        // The player can change it in the settings, which are a book too.
        if (highest != Config.get().bookHeight().getHighest()) place();
        updateFields();
        giveFocus();
        BookSkin skin = Skins.active();
        List<BookOverlay> above = showing();
        boolean onNote = note.covers(bookX(mouseX), bookY(mouseY));
        Pen pen = pen(g, above.isEmpty() && !onNote, mouseX, mouseY);
        Pen notes = pen(g, above.isEmpty(), mouseX, mouseY);
        Pen still = pen(g, false, mouseX, mouseY);
        notes.setGround(BookGround.NOTE);
        still.setGround(BookGround.NOTE);
        var pose = g.pose();
        pose.pushMatrix();
        pose.translate(originX, originY);
        pose.scale(scale, scale);
        strip.draw(pen, tab);
        note.drawBehind(notes, still, delta);
        skin.background(g, 0, 0);
        for (BookPage page : List.of(tab.left(), tab.right())) {
            page.draw(pen, delta);
            for (BookWidget widget : page.widgets()) if (widget.isVisible()) widget.draw(pen, delta);
        }
        pose.popMatrix();
        if (note.isOpen()) {
            g.nextStratum();
            pose.pushMatrix();
            pose.translate(originX, originY);
            pose.scale(scale, scale);
            note.drawOpen(notes, still, delta);
            pose.popMatrix();
        }
        if (notes.getTooltip() != null) pen = notes;
        for (BookOverlay open : above) {
            g.nextStratum();
            if (open.dims()) g.fill(0, 0, width, height, (int) (0x59 * open.getProgress()) << 24 | 0x140a04);
            pose.pushMatrix();
            pose.translate(originX, originY);
            pose.scale(scale, scale);
            pen = pen(g, open == above.getLast(), mouseX, mouseY);
            pen.setGround(BookGround.NOTE);
            open.drawMoving(pen, delta);
            pose.popMatrix();
        }
        if (pen.getTooltip() != null) g.setTooltipForNextFrame(font, pen.getTooltip(), Optional.empty(), mouseX, mouseY);
    }

    /** Only what is on top reacts to the mouse. */
    private Pen pen(GuiGraphicsExtractor g, boolean onTop, int mouseX, int mouseY) {
        return onTop ? new Pen(g, font, Skins.active(), bookX(mouseX), bookY(mouseY)) : new Pen(g, font, Skins.active(), NOWHERE, NOWHERE);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == InputConstants.MOUSE_BUTTON_RIGHT) return rightClick(bookX(event.x()), bookY(event.y()));
        if (event.button() != InputConstants.MOUSE_BUTTON_LEFT) return false;
        double x = bookX(event.x());
        double y = bookY(event.y());
        updateFields();
        if (!showing().isEmpty()) {
            clickOverlay(x, y, event, doubleClick);
            updateFields();
            return true;
        }
        if (note.onCorner(x, y)) {
            note.toggle();
            clickSound();
            return true;
        }
        if (note.covers(x, y)) return clickNote(x, y, event, doubleClick);
        BookTab clicked = strip.tabAt(x, y);
        if (clicked != null) {
            openTab(clicked);
            clickSound();
            return true;
        }
        TabStrip.Hit hit = strip.click(x, y);
        if (hit != TabStrip.Hit.NOTHING) {
            clickSound();
            if (hit == TabStrip.Hit.SETTINGS) minecraft.gui.setScreen(BookbinderSettings.createScreen(this, getBookId().getNamespace()));
            return true;
        }
        if (clickFields(usableFields(), x, y, event, doubleClick)) return true;
        for (ScrollArea scroll : scrolls()) if (scroll.grab(x, y)) return true;
        focusHome();
        boolean used = clickWidgets(tab.right(), x, y, doubleClick) || clickWidgets(tab.left(), x, y, doubleClick) || clickPages(x, y, doubleClick);
        updateFields();
        if (used) clickSound();
        return used;
    }

    /** The innermost widget that has something for it. */
    private boolean rightClick(double x, double y) {
        updateFields();
        // Right next to an open menu, the player wants the one of something else. One that is closing does not matter anymore.
        if (!showing().isEmpty() && showing().getLast() instanceof ContextMenu menu && (!menu.isOpen() || !menu.getArea().contains(x, y))) {
            menu.hide();
            updateFields();
        }
        if (held != null || marking != null || overlays.size() < showing().size()) return false;
        boolean onNote = overlays.isEmpty() && note.covers(x, y);
        for (Part part : (onNote ? noteParts() : activeParts()).reversed()) {
            if (!part.clip.contains(x, y) || !part.widget.getArea().contains(x, y) || !part.widget.rightClick(x, y)) continue;
            updateFields();
            clickSound();
            return true;
        }
        return false;
    }

    /** If it lies on the page, a click next to everything on it puts it away. */
    private boolean clickNote(double x, double y, MouseButtonEvent event, boolean doubleClick) {
        List<Part> parts = noteParts();
        if (clickFields(fieldsOf(parts), x, y, event, doubleClick)) return true;
        for (Part part : parts) if (part.widget.getScroll() != null && part.widget.getScroll().grab(x, y)) return true;
        focusHome();
        for (BookWidget widget : note.widgets()) {
            if (!widget.isVisible() || !widget.getArea().contains(x, y) || !widget.click(x, y, doubleClick)) continue;
            held = widget;
            updateFields();
            clickSound();
            return true;
        }
        if (!note.isOpen()) return false;
        note.close();
        clickSound();
        return true;
    }

    /** Nothing below it gets the click, not even while it is closing. */
    private void clickOverlay(double x, double y, MouseButtonEvent event, boolean doubleClick) {
        BookOverlay overlay = showing().getLast();
        if (!overlay.isOpen()) return;
        if (!overlay.getArea().contains(x, y)) {
            overlay.close();
            return;
        }
        if (!overlay.acceptsClick(doubleClick)) return;
        if (clickFields(usableFields(), x, y, event, doubleClick)) return;
        for (ScrollArea scroll : scrolls()) if (scroll.grab(x, y)) return;
        focusHome();
        if (!overlay.click(x, y, doubleClick)) return;
        held = overlay;
        clickSound();
    }

    /** The one drawn last is on top. */
    private boolean clickWidgets(BookPage page, double x, double y, boolean doubleClick) {
        for (BookWidget widget : List.copyOf(page.widgets()).reversed()) {
            if (!widget.isVisible() || !widget.getArea().contains(x, y) || !widget.click(x, y, doubleClick)) continue;
            held = widget;
            return true;
        }
        return false;
    }

    private boolean clickFields(List<BookField> fields, double x, double y, MouseButtonEvent event, boolean doubleClick) {
        for (BookField field : fields) {
            if (field.box().visible && field.area().contains(x, y)) return clickField(field.box(), x, y, event, doubleClick);
        }
        return false;
    }

    private boolean clickField(AbstractWidget box, double x, double y, MouseButtonEvent event, boolean doubleClick) {
        setFocused(box);
        marking = box;
        x = Math.clamp(x, box.getX(), box.getRight() - 1.0);
        double inside = Math.clamp(y, box.getY(), box.getBottom() - 1.0);
        return box.mouseClicked(new MouseButtonEvent(x, inside, event.buttonInfo()), doubleClick);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        double y = bookY(event.y());
        if (marking != null) {
            return marking.mouseDragged(new MouseButtonEvent(bookX(event.x()), y, event.buttonInfo()), dx / scale, dy / scale);
        }
        if (held != null) {
            held.drag(bookX(event.x()), y);
            return true;
        }
        for (ScrollArea scroll : scrolls()) if (scroll.drag(y)) return true;
        return false;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        letGo();
        return super.mouseReleased(event);
    }

    private void letGo() {
        marking = null;
        if (held != null) held.release();
        held = null;
        scrolls().forEach(ScrollArea::release);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        updateFields();
        if (!overlays.isEmpty()) {
            if (activeParts().stream().noneMatch(it -> it.widget.key(event))) {
                if (event.isEscape()) {
                    letGo();
                    overlays.getLast().close();
                } else if (getFocused() != null && getFocused().keyPressed(event)) {
                    revealFocused();
                }
            }
            updateFields();
            return true;
        }
        for (Part part : activeParts()) if (part.widget.key(event)) return true;
        if (event.isEscape() && note.isOpen()) {
            note.close();
            return true;
        }
        boolean used = super.keyPressed(event);
        if (used) revealFocused();
        return used;
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        boolean used = super.charTyped(event);
        if (used) revealFocused();
        return used;
    }

    /** Whoever types wants to see it, even if the field is scrolled out of the view. */
    private void revealFocused() {
        var all = activeParts();
        for (Part part : all) {
            BookField field = part.widget.getField();
            if (field == null || field.box() != getFocused()) continue;
            Area cursor = field.box() instanceof AreaBox box ? box.getCursorArea() : part.widget.getArea();
            for (Part outer : all) {
                ScrollArea scroll = outer.widget.getScroll();
                if (scroll == null || outer.widget == part.widget || !contains(outer.widget, part.widget)) continue;
                scroll.reveal(cursor.y() - scroll.getView().y() + scroll.getOffset() - REVEALED_AROUND, cursor.h() + 2 * REVEALED_AROUND);
            }
            return;
        }
    }

    private static boolean contains(BookWidget outer, BookWidget wanted) {
        return outer.getChildren().stream().anyMatch(it -> it == wanted || contains(it, wanted));
    }

    /** Scrolls the part below the mouse, otherwise the first one on this page. */
    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        double x = bookX(mouseX);
        double y = bookY(mouseY);
        ScrollArea found = null;
        ScrollArea below = null;
        boolean onNote = overlays.isEmpty() && note.covers(x, y);
        // The last one is the innermost.
        for (Part part : (onNote ? noteParts() : activeParts()).reversed()) {
            if (part.clip.contains(x, y) && part.widget.getArea().contains(x, y) && part.widget.scroll(x, y, vertical)) return true;
        }
        for (ScrollArea scroll : onNote ? noteParts().stream().map(it -> it.widget.getScroll()).filter(Objects::nonNull).toList() : scrolls()) {
            if (scroll.canScroll() && scroll.getView().contains(x, y)) below = scroll;
            if (found == null && (!overlays.isEmpty() || onNote || scroll.getView().x() < FOLD == x < FOLD)) found = scroll;
        }
        if (below != null) found = below;
        if (found == null) return false;
        found.scrollBy(-vertical * SCROLL_STEP);
        return true;
    }
}
