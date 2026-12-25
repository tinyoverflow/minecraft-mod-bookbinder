package me.tinyoverflow.bookbinder.example;

import java.util.List;
import me.tinyoverflow.bookbinder.api.Area;
import me.tinyoverflow.bookbinder.api.BookColor;
import me.tinyoverflow.bookbinder.api.BookPage;
import me.tinyoverflow.bookbinder.api.ButtonStyle;
import me.tinyoverflow.bookbinder.api.Pen;
import me.tinyoverflow.bookbinder.api.ProgressBar;
import me.tinyoverflow.bookbinder.api.widget.BookWidget;
import me.tinyoverflow.bookbinder.api.widget.Picture;
import me.tinyoverflow.bookbinder.api.widget.TextButton;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/** Bars, a picture and badges. */
final class DisplayPages {
    private final ProgressBar health = new ProgressBar();
    private final ProgressBar progress = new ProgressBar();
    private int hearts = 14;
    private double loaded = .4;

    final BookPage left = new BarPage();
    final BookPage right = new PicturePage();

    DisplayPages() {
        health.setShowsLoss(true);
    }

    private final class BarPage implements BookPage {
        private final List<BookWidget> buttons = List.of(
            button(16, 62, 55, "Damage", () -> hearts = Math.max(0, hearts - 3)),
            button(74, 62, 55, "More", () -> hearts = Math.max(0, hearts - 9)),
            button(132, 62, 56, "Heal", () -> hearts = Math.min(20, hearts + 5)),
            button(16, 116, 84, "Continue", () -> loaded = loaded >= 1 ? 0 : Math.min(1, loaded + .2)));

        private static TextButton button(int x, int y, int w, String label, Runnable click) {
            return new TextButton(new Area(x, y, w, 17), Component.literal(label), ButtonStyle.NORMAL, click);
        }

        @Override
        public void draw(Pen pen, float delta) {
            var colors = pen.getSkin().getPage();
            var g = pen.getGraphics();
            pen.heading("Bars", 101);
            pen.text("Health", 16, 36, colors.text(), colors.shadow());
            pen.textRight(hearts + " / 20", 188, 36, colors.muted(), colors.shadow());
            health.setValue(hearts / 20.0);
            health.draw(g, 16, 47, 172, 9, BookColor.RED);

            pen.text("Progress", 16, 92, colors.text(), colors.shadow());
            pen.textRight(Math.round(loaded * 100) + " %", 188, 92, colors.muted(), colors.shadow());
            progress.setValue(loaded);
            progress.draw(g, 16, 103, 172, 7, loaded >= 1 ? BookColor.GREEN : BookColor.GOLD);

            pen.text("Colors", 16, 146, colors.text(), colors.shadow());
            var all = BookColor.values();
            for (int i = 0; i < all.length; i++) {
                pen.getSkin().bar(g, 16 + i % 2 * 88, 158 + i / 2 * 11, 84, 7, 1 - i * .08, 0, pen.getSkin().getColor(all[i]));
            }
        }

        @Override
        public List<BookWidget> widgets() {
            return buttons;
        }
    }

    private static final class PicturePage implements BookPage {
        private final List<BookWidget> picture = List.of(
            new Picture(new Area(206, 32, 176, 101), Identifier.withDefaultNamespace("textures/gui/title/background/panorama_0.png"), 1024, 1024));

        @Override
        public void draw(Pen pen, float delta) {
            var colors = pen.getSkin().getPage();
            pen.heading("Picture and badges", 294);
            pen.text("New chests", 206, 146, colors.text(), colors.shadow());
            pen.badge("3", 382, 144);
            pen.text("Found", 206, 162, colors.text(), colors.shadow());
            pen.badge("128", 382, 160);
        }

        @Override
        public List<BookWidget> widgets() {
            return picture;
        }
    }
}
