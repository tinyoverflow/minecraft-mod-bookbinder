package io.github.tinyoverflow.bookbinder.api;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.tinyoverflow.bookbinder.internal.BookLayout;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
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

    private final List<BookField> fields = new ArrayList<>();
    private List<BookTab> tabs = List.of();
    private List<ItemStack> icons = List.of();
    private BookTab tab;
    private boolean shown;
    private float scale = 1;
    private float originX;
    private float originY;

    /** The field in which the mouse was pressed. Dragging selects text in it, even next to the field. */
    private EditBox marking;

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
        this.tab = tabs.stream().filter(it -> it.id().equals(tab.id())).findFirst()
            .orElseThrow(() -> new IllegalArgumentException("The book has no tab " + tab.id()));
        if (!shown) return;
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
        marking = null;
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
        for (int i = 0; i < fields.size(); i++) if (fields.get(i).box() == getFocused()) focusedBefore = i;
        super.rebuildWidgets();
        focusedBefore = -1;
    }

    @Override
    protected void setInitialFocus() {
        if (focusedBefore >= 0 && focusedBefore < fields.size() && fields.get(focusedBefore).box().visible) {
            setFocused(fields.get(focusedBefore).box());
        } else {
            focusHome();
        }
    }

    @Override
    public void removed() {
        for (BookField field : fields) field.box().setFocused(false);
        super.removed();
    }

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
    }

    private void focusHome() {
        for (BookField field : fields) {
            if (!field.home() || !field.box().visible) continue;
            if (getFocused() != field.box()) setFocused(field.box());
            return;
        }
        clearFocus();
    }

    private List<ScrollArea> scrolls() {
        var all = new ArrayList<>(tab.left().scrolls());
        all.addAll(tab.right().scrolls());
        return all;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        BookSkin skin = Skins.active();
        var pen = new Pen(g, font, skin, bookX(mouseX), bookY(mouseY));
        var pose = g.pose();
        pose.pushMatrix();
        pose.translate(originX, originY);
        pose.scale(scale, scale);
        drawTabs(pen);
        skin.background(g, 0, 0);
        tab.left().draw(pen, delta);
        tab.right().draw(pen, delta);
        pose.popMatrix();
        if (pen.getTooltip() != null) g.setTooltipForNextFrame(font, pen.getTooltip(), Optional.empty(), mouseX, mouseY);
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
        for (int i = 0; i < tabs.size(); i++) {
            if (!tabArea(i).contains(x, y)) continue;
            openTab(tabs.get(i));
            clickSound();
            return true;
        }
        for (BookField field : fields) {
            if (field.box().visible && field.area().contains(x, y)) return clickField(field.box(), x, y, event, doubleClick);
        }
        for (ScrollArea scroll : scrolls()) if (scroll.grab(x, y)) return true;
        focusHome();
        boolean hit = clickPages(x, y, doubleClick);
        updateFields();
        if (hit) clickSound();
        return hit;
    }

    private boolean clickField(EditBox box, double x, double y, MouseButtonEvent event, boolean doubleClick) {
        setFocused(box);
        marking = box;
        double inside = Math.clamp(y, box.getY(), box.getBottom() - 1.0);
        return box.mouseClicked(new MouseButtonEvent(x, inside, event.buttonInfo()), doubleClick);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        double y = bookY(event.y());
        if (marking != null) {
            return marking.mouseDragged(new MouseButtonEvent(bookX(event.x()), y, event.buttonInfo()), dx / scale, dy / scale);
        }
        for (ScrollArea scroll : scrolls()) if (scroll.drag(y)) return true;
        return false;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        marking = null;
        scrolls().forEach(ScrollArea::release);
        return super.mouseReleased(event);
    }

    /** Scrolls the page below the mouse, even if the mouse is next to the scrolling part. */
    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        boolean left = bookX(mouseX) < FOLD;
        for (ScrollArea scroll : scrolls()) {
            if (scroll.getView().x() < FOLD != left) continue;
            scroll.setOffset(scroll.getOffset() - (int) (vertical * SCROLL_STEP));
            return true;
        }
        return false;
    }
}
