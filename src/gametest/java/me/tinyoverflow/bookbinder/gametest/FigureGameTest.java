package me.tinyoverflow.bookbinder.gametest;

import static me.tinyoverflow.bookbinder.gametest.SkinGameTest.check;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.function.Consumer;
import me.tinyoverflow.bookbinder.api.Area;
import me.tinyoverflow.bookbinder.api.BookPage;
import me.tinyoverflow.bookbinder.api.BookTab;
import me.tinyoverflow.bookbinder.api.BookbinderScreen;
import me.tinyoverflow.bookbinder.api.Pen;
import me.tinyoverflow.bookbinder.api.widget.BookEntity;
import me.tinyoverflow.bookbinder.api.widget.BookWidget;
import me.tinyoverflow.bookbinder.api.widget.EntityCrop;
import me.tinyoverflow.bookbinder.api.widget.EntityFace;
import me.tinyoverflow.bookbinder.api.widget.EntityMotion;
import me.tinyoverflow.bookbinder.api.widget.EntityView;
import me.tinyoverflow.bookbinder.example.FigureModel;
import me.tinyoverflow.bookbinder.example.NoteBook;
import me.tinyoverflow.bookbinder.internal.BookClock;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;

/** Turns and zooms figures, and takes pictures of all mobs. */
public class FigureGameTest implements FabricClientGameTest {
    private ClientGameTestContext context;
    private Driver driver;

    @Override
    public void runTest(ClientGameTestContext context) {
        this.context = context;
        driver = new Driver(context);
        driver.window(1920, 1080, 3);
        context.runOnClient(client -> BookClock.millis = () -> 0);
        try {
            withoutAWorld();
            try (var game = context.worldBuilder().create()) {
                driver.window(1920, 1080, 3);
                turns();
                gallery("figures-flat", 0, false);
                gallery("figures-body-1", 0, true);
                gallery("figures-body-2", 45, true);
                gallery("figures-head-1", 0, null);
                gallery("figures-head-2", 45, null);
            }
        } finally {
            BookClock.millis = Util::getMillis;
        }
    }

    private void withoutAWorld() {
        context.setScreen(NoteBook::new);
        driver.click(context.computeOnClient(client -> ((NoteBook) client.gui.screen()).getTabArea(((NoteBook) client.gui.screen()).getTab().id().withPath("figures"))));
        driver.point(-500, -500);
        context.waitTicks(3);
        context.takeScreenshot("figures-without-world");
    }

    private EntityView large(NoteBook book) {
        return (EntityView) find(book.getTab().right().widgets(), it -> it instanceof EntityView view && view.getArea().h() > 60);
    }

    private static BookWidget find(Iterable<? extends BookWidget> widgets, java.util.function.Predicate<BookWidget> wanted) {
        for (BookWidget widget : widgets) {
            if (wanted.test(widget)) return widget;
            BookWidget inside = find(widget.getChildren(), wanted);
            if (inside != null) return inside;
        }
        return null;
    }

    private void turns() {
        context.setScreen(NoteBook::new);
        driver.click(context.computeOnClient(client -> ((NoteBook) client.gui.screen()).getTabArea(((NoteBook) client.gui.screen()).getTab().id().withPath("figures"))));
        driver.point(-500, -500);
        context.waitTicks(3);
        context.takeScreenshot("figures");
        Area area = context.computeOnClient(client -> large((NoteBook) client.gui.screen()).getArea());
        double x = area.x() + area.w() / 2.0;
        double y = area.y() + area.h() / 2.0;
        double before = context.computeOnClient(client -> large((NoteBook) client.gui.screen()).getTurn());
        driver.point(x, y);
        context.getInput().holdMouse(InputConstants.MOUSE_BUTTON_LEFT);
        context.waitTick();
        driver.point(x + 20, y + 10);
        context.getInput().releaseMouse(InputConstants.MOUSE_BUTTON_LEFT);
        context.waitTick();
        book(book -> check(Math.abs(large(book).getTurn() - before - 40) < 1, "Turned to " + large(book).getTurn()));
        context.getInput().scroll(3);
        context.waitTick();
        book(book -> check(large(book).getZoom() > 1.5, "Zoom: " + large(book).getZoom()));
        context.takeScreenshot("figures-turned");
        context.getInput().scroll(-10);
        context.waitTick();
        book(book -> check(large(book).getZoom() == 1, "Not back: " + large(book).getZoom()));
        // A double click puts it back.
        context.waitTicks(10);
        driver.click(x, y);
        driver.click(x, y);
        book(book -> check(large(book).getTurn() == before, "Not put back: " + large(book).getTurn()));
        for (EntityType<?> type : new EntityType<?>[] {EntityTypes.ENDER_DRAGON, EntityTypes.CHICKEN, EntityTypes.PLAYER}) {
            book(book -> book.figures.selected = new FigureModel.Figure(type.getDescription().getString(), type));
            context.waitTicks(2);
            context.takeScreenshot("figures-" + type.toShortString());
        }
        book(book -> book.figures.selected = book.figures.figures.getFirst());
        context.waitTicks(40);
        context.takeScreenshot("figures-uuid");
        book(book -> book.figures.selected = book.figures.figures.get(1));
        context.waitTicks(20);
        context.takeScreenshot("figures-layer");
        book(book -> book.figures.outerLayer = false);
        context.waitTicks(3);
        context.takeScreenshot("figures-no-layer");
    }

    /** @param body null for the head */
    private void gallery(String name, int from, Boolean body) {
        context.setScreen(() -> new Gallery(from, body));
        context.waitTicks(3);
        context.takeScreenshot(name);
        context.runOnClient(client -> {
            var gallery = (Gallery) client.gui.screen();
            for (int i = 0; i < gallery.widgets.size(); i++) {
                boolean shown = gallery.widgets.get(i) instanceof EntityView view ? view.isShown() : ((EntityFace) gallery.widgets.get(i)).isShown();
                check(shown, name + ": nothing at " + i);
            }
        });
    }

    /** Everything next to each other, without a book. */
    private static final class Gallery extends Screen {
        private final java.util.List<BookWidget> widgets = new java.util.ArrayList<>();

        private Gallery(int from, Boolean body) {
            super(Component.literal("Gallery"));
            boolean flat = Boolean.FALSE.equals(body);
            var all = new FigureModel().figures;
            for (int i = from; i < all.size(); i++) {
                Object entity = all.get(i).entity();
                BookEntity who = entity instanceof EntityType<?> type ? BookEntity.of(type) : BookEntity.player((java.util.UUID) entity);
                int size = flat ? 40 : 66;
                int columns = flat ? 14 : 9;
                int place = i - from;
                if (!flat && place >= 45) break;
                var area = new Area(6 + place % columns * (size + 4), 4 + place / columns * (size + 4), size, size);
                BookWidget widget = flat ? new EntityFace(() -> who, size) : new EntityView(() -> who).setCrop(body == null ? EntityCrop.HEAD : EntityCrop.BODY).setMotion(EntityMotion.STILL);
                widget.setArea(area);
                widgets.add(widget);
            }
        }

        @Override
        public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
            g.fill(0, 0, width, height, 0xfff0e2be);
            var pen = new Pen(g, font, me.tinyoverflow.bookbinder.api.Skins.active(), mouseX, mouseY);
            for (BookWidget widget : widgets) {
                Area area = widget.getArea();
                g.fill(area.x(), area.y(), area.x() + area.w(), area.y() + area.h(), 0xffe2cf9f);
                widget.draw(pen, delta);
            }
        }
    }

    private void book(Consumer<NoteBook> action) {
        context.runOnClient(client -> action.accept((NoteBook) client.gui.screen()));
    }
}
