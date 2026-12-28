package me.tinyoverflow.bookbinder.api.settings;

import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;
import me.tinyoverflow.bookbinder.api.BookNote;
import me.tinyoverflow.bookbinder.api.BookPage;
import me.tinyoverflow.bookbinder.api.BookTab;
import me.tinyoverflow.bookbinder.api.BookbinderScreen;
import me.tinyoverflow.bookbinder.api.Pen;
import me.tinyoverflow.bookbinder.api.ScrollArea;
import me.tinyoverflow.bookbinder.api.widget.BookWidget;
import me.tinyoverflow.bookbinder.internal.Config;
import me.tinyoverflow.bookbinder.internal.Errors;
import me.tinyoverflow.bookbinder.internal.ForeignSettings;
import me.tinyoverflow.bookbinder.internal.JsonFile;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.ConfirmLinkScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix3x2f;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** The settings of all mods. If the code of a mod fails, only its chapter is replaced by a hint. */
final class SettingsBook extends BookbinderScreen {
    private static final Logger LOGGER = LoggerFactory.getLogger("Bookbinder");

    /** Null for the game. */
    private final Screen parent;
    /** The chapter this book was opened for, null for the table of contents. */
    private String start;
    /** Created when it is needed, and keeps its selection. */
    private ContentsPages contents;
    private Pages pages;
    private ModEntry mod;
    /** Its note may still be moving away, but must not be asked for anything. */
    private Pages failed;
    private final BookNote<Sheet> note = new BookNote<Sheet>(() -> pages.getSheets(), () -> pages.getSelected(), this::createContent)
        .setTitle(it -> failed == it.pages() ? null : it.pages().getTitle(it)).setPosition(it -> it.pages().getPosition(it)).setQuery(() -> pages.getQuery());

    SettingsBook(Screen parent, String start) {
        super(Component.translatable("bookbinder.settings"));
        this.parent = parent;
        this.start = start;
    }

    /** Shows whatever is open right now. */
    private record Current(Supplier<BookPage> page, Supplier<BookNote<?>> note) implements BookPage {
        @Override public void draw(Pen pen, float delta) { page.get().draw(pen, delta); }
        @Override public boolean click(double x, double y, boolean doubleClick) { return page.get().click(x, y, doubleClick); }
        @Override public List<BookWidget> widgets() { return page.get().widgets(); }
        @Override public List<ScrollArea> scrolls() { return page.get().scrolls(); }
        @Override public BookNote<?> getNote() { return note.get(); }
    }

    private BookWidget createContent(Sheet sheet) {
        return sheet.pages().createContent(sheet).setVisible(() -> failed != sheet.pages());
    }

    @Override
    protected List<BookTab> tabs() {
        if (start == null) openContents();
        else open(ModEntry.of(start));
        return List.of(new BookTab(Identifier.fromNamespaceAndPath("bookbinder", "settings"), getTitle(), () -> ItemStack.EMPTY,
            new Current(() -> pages.getLeft(), this::currentNote), new Current(() -> pages.getRight(), () -> null)));
    }

    /** A page of a mod can bring its own. */
    private BookNote<?> currentNote() {
        BookNote<?> own = pages.getRight().getNote();
        return own == null ? note : own;
    }

    private void openContents() {
        ModEntry before = mod;
        start = null;
        mod = null;
        boolean all = Config.get().allMods().isActive();
        if (contents == null || contents.isAll() != all) contents = new ContentsPages(all, this::open, this::openForeign, it -> ConfirmLinkScreen.confirmLinkNow(this, it));
        // Whoever comes from a chapter wants to know more about that mod.
        if (before != null) contents.show(before);
        pages = contents;
    }

    private boolean openForeign(ModEntry mod) {
        Screen screen = ForeignSettings.create(mod.id(), this);
        if (screen == null) return false;
        try {
            minecraft.gui.setScreen(screen);
            return true;
        } catch (Throwable e) {
            if (Errors.isFatal(e)) throw e;
            LOGGER.error("The settings of {} could not be shown", mod.id(), e);
            minecraft.gui.setScreen(this);
            return false;
        }
    }

    private void back() {
        if (start == null) openContents();
        else onClose();
    }

    private void open(ModEntry mod) {
        this.mod = mod;
        // In case it fails already while it is created.
        pages = new BrokenPages(mod, this::back);
        guard(() -> {
            var chapter = mod.id().equals(ModEntry.OWN) ? OwnChapter.create() : Registry.create(mod.id());
            var opened = new ChapterPages(mod, chapter, this::back, start == null ? null : this::openContents);
            // The first time a screen opens there is nothing around it to catch an error, so it has to happen here.
            for (BookPage page : List.of(opened.getLeft(), opened.getRight())) {
                page.scrolls();
                page.widgets().forEach(SettingsBook::touch);
                page.getNote();
            }
            pages = opened;
            return true;
        });
    }

    /** Asks a widget for everything that the book needs to know when it opens. */
    private static void touch(BookWidget widget) {
        if (!widget.isVisible()) return;
        if (widget.getField() != null) widget.getField().visible().getAsBoolean();
        widget.getScroll();
        widget.getOverlay();
        widget.getChildren().forEach(SettingsBook::touch);
    }

    /** Runs something that can reach the code of a mod. */
    private boolean guard(BooleanSupplier action) {
        ModEntry before = mod;
        try {
            return action.getAsBoolean();
        } catch (Throwable e) {
            // A click can have opened the chapter just now.
            ModEntry cause = mod != null ? mod : before;
            // The library itself has no excuse.
            if (Errors.isFatal(e) || cause == null || cause.id().equals(ModEntry.OWN)) throw e;
            LOGGER.error("The settings of {} have failed", cause.id(), e);
            failed = pages;
            pages = new BrokenPages(cause, this::back);
            return true;
        }
    }

    @Override
    protected void rebuildWidgets() {
        guard(() -> {
            super.rebuildWidgets();
            return true;
        });
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        Pages before = pages;
        var pose = new Matrix3x2f(g.pose());
        guard(() -> {
            super.extractRenderState(g, mouseX, mouseY, delta);
            return true;
        });
        if (pages != before) g.pose().set(pose);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        return guard(() -> super.mouseClicked(event, doubleClick));
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        return guard(() -> super.mouseDragged(event, dx, dy));
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        return guard(() -> super.mouseReleased(event));
    }

    @Override
    public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
        return guard(() -> super.mouseScrolled(x, y, horizontal, vertical));
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        return guard(() -> super.keyPressed(event));
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        return guard(() -> super.charTyped(event));
    }

    @Override
    public void removed() {
        guard(() -> {
            super.removed();
            return true;
        });
        JsonFile.flush();
    }

    @Override
    public void onClose() {
        minecraft.gui.setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() {
        return parent != null && parent.isPauseScreen();
    }
}
