package me.tinyoverflow.bookbinder.api;

import com.mojang.blaze3d.platform.InputConstants;
import me.tinyoverflow.bookbinder.internal.BookLayout;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import me.tinyoverflow.bookbinder.api.widget.BookOverlay;
import me.tinyoverflow.bookbinder.api.widget.BookWidget;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;

/**
 * An open book with tabs at the left edge.
 * Pages use book coordinates: the origin is the top left corner of the cover, the book is 396 wide and 220 high,
 * and the fold is at 198. On small windows the whole book shrinks.
 */
public abstract class BookbinderScreen extends Screen {
    private static final int FOLD = BookLayout.WIDTH / 2;
    private static final int SCROLL_STEP = 22;

    /** Out of reach for everything below something that has opened. */
    private static final double NOWHERE = -9999;

    private final List<BookField> fields = new ArrayList<>();
    /** Text fields of the widgets that are part of this screen right now. */
    private final List<EditBox> widgetBoxes = new ArrayList<>();
    private List<BookTab> tabs = List.of();
    private List<ItemStack> icons = List.of();
    private BookTab tab;
    private boolean shown;
    private float scale = 1;
    private float originX;
    private float originY;

    /** The field in which the mouse was pressed. Dragging selects text in it, even next to the field. */
    private EditBox marking;

    /** The widget in which the mouse was pressed. */
    private BookWidget held;

    /** What has opened above the pages. It gets all input. */
    private BookOverlay overlay;
    private GuiEventListener focusedBelow;

    /** Index of the field that has to get its focus back after the window was resized. */
    private int focusedBefore = -1;

    protected BookbinderScreen(Component title) {
        super(title);
    }

    /** One to six tabs with different ids. Called once, when the book needs them for the first time. The first one is open at the beginning. */
    protected abstract List<BookTab> tabs();

    /** Creates the text fields. Called again when the window is resized, so keep their texts yourself. */
    protected void initBook() {}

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
        letGo();
        for (var part : parts(before)) if (part.widget.getOverlay() != null) part.widget.getOverlay().hide();
        tabOpened(this.tab);
        updateFields();
        focusHome();
    }

    private void loadTabs() {
        if (tab != null) return;
        List<BookTab> all = List.copyOf(tabs());
        if (all.isEmpty() || all.size() > BookLayout.MAX_TABS) {
            throw new IllegalArgumentException("A book needs 1 to " + BookLayout.MAX_TABS + " tabs, not " + all.size());
        }
        tabs = all;
        icons = all.stream().map(it -> it.icon().get()).toList();
        tab = all.getFirst();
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

    /** Where a tab can be clicked. */
    public static Area tabArea(int index) {
        return BookLayout.tab(index);
    }

    public static Area tabIcon(int index, boolean active) {
        return BookLayout.tabIcon(index, active);
    }

    @Override
    protected final void init() {
        loadTabs();
        int guiScale = minecraft.getWindow().getGuiScale();
        scale = BookLayout.scale(width, height);
        originX = BookLayout.wholePixel((width - (BookLayout.WIDTH + BookLayout.TABS_WIDTH) * scale) / 2 + BookLayout.TABS_WIDTH * scale, guiScale);
        originY = BookLayout.wholePixel((height - BookLayout.HEIGHT * scale) / 2, guiScale);
        fields.clear();
        widgetBoxes.clear();
        letGo();
        initBook();
        if (!shown) {
            shown = true;
            tabOpened(tab);
        }
        updateFields();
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

    /** Hidden fields must not get any input. */
    private void updateFields() {
        for (BookField field : fields) {
            field.box().visible = field.visible().getAsBoolean();
            if (!field.box().visible && getFocused() == field.box()) clearFocus();
        }
        BookOverlay now = parts(tab).stream().map(it -> it.widget.getOverlay()).filter(it -> it != null && it.isOpen()).findFirst().orElse(null);
        BookOverlay before = overlay;
        overlay = now;
        if (before == null && now != null) focusedBelow = getFocused();
        List<EditBox> boxes = widgetFields().stream().map(BookField::box).toList();
        for (EditBox box : List.copyOf(widgetBoxes)) {
            if (boxes.contains(box)) continue;
            if (getFocused() == box) clearFocus();
            removeWidget(box);
            widgetBoxes.remove(box);
        }
        for (EditBox box : boxes) {
            if (widgetBoxes.contains(box)) continue;
            addWidget(box);
            widgetBoxes.add(box);
        }
        if (before == now) return;
        if (now == null && usableFields().stream().anyMatch(it -> it.box() == focusedBelow && it.box().visible)) setFocused(focusedBelow);
        else focusHome();
    }

    /** A widget and the part of the book in which it is visible. */
    private record Part(BookWidget widget, Area clip) {}

    private static List<Part> parts(BookTab tab) {
        var all = new ArrayList<Part>();
        var book = new Area(0, 0, BookLayout.WIDTH, BookLayout.HEIGHT);
        for (BookWidget widget : tab.left().widgets()) collect(widget, book, all);
        for (BookWidget widget : tab.right().widgets()) collect(widget, book, all);
        return all;
    }

    private static void collect(BookWidget widget, Area clip, List<Part> all) {
        if (!widget.isVisible()) return;
        all.add(new Part(widget, clip));
        for (BookWidget child : widget.getChildren()) collect(child, clip.intersect(widget.getArea()), all);
    }

    /** Everything that gets input at the moment. */
    private List<Part> activeParts() {
        if (overlay == null) return parts(tab);
        var all = new ArrayList<Part>();
        collect(overlay, overlay.getArea(), all);
        return all;
    }

    private List<BookField> widgetFields() {
        var all = new ArrayList<BookField>();
        for (Part part : activeParts()) {
            BookField field = part.widget.getField();
            if (field != null) all.add(new BookField(field.box(), field.area().intersect(part.clip), field.visible(), field.home()));
        }
        return all;
    }

    private List<BookField> usableFields() {
        var all = new ArrayList<BookField>();
        if (overlay == null) all.addAll(fields);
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
        if (overlay != null) return all;
        all.addAll(tab.left().scrolls());
        all.addAll(tab.right().scrolls());
        return all;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        updateFields();
        BookSkin skin = Skins.active();
        BookOverlay open = showingOverlay();
        var pen = open == null ? new Pen(g, font, skin, bookX(mouseX), bookY(mouseY)) : new Pen(g, font, skin, NOWHERE, NOWHERE);
        var pose = g.pose();
        pose.pushMatrix();
        pose.translate(originX, originY);
        pose.scale(scale, scale);
        drawTabs(pen);
        skin.background(g, 0, 0);
        for (BookPage page : List.of(tab.left(), tab.right())) {
            page.draw(pen, delta);
            for (BookWidget widget : page.widgets()) if (widget.isVisible()) widget.draw(pen, delta);
        }
        pose.popMatrix();
        if (open != null) {
            g.nextStratum();
            if (open.dims()) g.fill(0, 0, width, height, (int) (0x59 * open.getProgress()) << 24 | 0x140a04);
            pose.pushMatrix();
            pose.translate(originX, originY);
            pose.scale(scale, scale);
            pen = new Pen(g, font, skin, bookX(mouseX), bookY(mouseY));
            pen.setGround(BookGround.NOTE);
            open.draw(pen, delta);
            pose.popMatrix();
        }
        if (pen.getTooltip() != null) g.setTooltipForNextFrame(font, pen.getTooltip(), Optional.empty(), mouseX, mouseY);
    }

    /** Also while it is closing. */
    private BookOverlay showingOverlay() {
        return overlay != null ? overlay : parts(tab).stream().map(it -> it.widget.getOverlay()).filter(it -> it != null && it.isShowing()).findFirst().orElse(null);
    }

    private void drawTabs(Pen pen) {
        for (int i = 0; i < tabs.size(); i++) {
            Area area = tabArea(i);
            boolean active = tabs.get(i) == tab;
            Area icon = tabIcon(i, active);
            pen.getSkin().tab(pen.getGraphics(), area.x() + (active ? 0 : BookLayout.TAB_INSET), area.y(), active);
            pen.getGraphics().fakeItem(icons.get(i), icon.x(), icon.y());
            if (pen.hovers(area)) pen.setTooltip(List.of(tabs.get(i).title()));
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() != InputConstants.MOUSE_BUTTON_LEFT) return false;
        double x = bookX(event.x());
        double y = bookY(event.y());
        updateFields();
        if (showingOverlay() != null) {
            clickOverlay(x, y, event, doubleClick);
            updateFields();
            return true;
        }
        for (int i = 0; i < tabs.size(); i++) {
            if (!tabArea(i).contains(x, y)) continue;
            openTab(tabs.get(i));
            clickSound();
            return true;
        }
        if (clickFields(x, y, event, doubleClick)) return true;
        for (ScrollArea scroll : scrolls()) if (scroll.grab(x, y)) return true;
        focusHome();
        boolean hit = clickWidgets(tab.right(), x, y, doubleClick) || clickWidgets(tab.left(), x, y, doubleClick) || clickPages(x, y, doubleClick);
        updateFields();
        if (hit) clickSound();
        return hit;
    }

    /** Nothing below it gets the click, not even while it is closing. */
    private void clickOverlay(double x, double y, MouseButtonEvent event, boolean doubleClick) {
        if (overlay == null) return;
        if (!overlay.getArea().contains(x, y)) {
            overlay.close();
            return;
        }
        if (!overlay.acceptsClick(doubleClick)) return;
        if (clickFields(x, y, event, doubleClick)) return;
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

    private boolean clickFields(double x, double y, MouseButtonEvent event, boolean doubleClick) {
        for (BookField field : usableFields()) {
            if (field.box().visible && field.area().contains(x, y)) return clickField(field.box(), x, y, event, doubleClick);
        }
        return false;
    }

    private boolean clickField(EditBox box, double x, double y, MouseButtonEvent event, boolean doubleClick) {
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
        if (overlay != null) {
            if (event.isEscape()) {
                letGo();
                overlay.close();
            } else if (getFocused() != null) getFocused().keyPressed(event);
            updateFields();
            return true;
        }
        for (Part part : activeParts()) if (part.widget.key(event)) return true;
        return super.keyPressed(event);
    }

    /** Scrolls the part below the mouse, otherwise the first one on this page. */
    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        double x = bookX(mouseX);
        double y = bookY(mouseY);
        ScrollArea found = null;
        ScrollArea below = null;
        for (ScrollArea scroll : scrolls()) {
            // The last one is the innermost.
            if (scroll.canScroll() && scroll.getView().contains(x, y)) below = scroll;
            if (found == null && (overlay != null || scroll.getView().x() < FOLD == x < FOLD)) found = scroll;
        }
        if (below != null) found = below;
        if (found == null) return false;
        found.scrollBy(-vertical * SCROLL_STEP);
        return true;
    }
}
