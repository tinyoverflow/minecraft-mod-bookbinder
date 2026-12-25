package me.tinyoverflow.bookbinder.example;

import me.tinyoverflow.bookbinder.api.BookColor;
import me.tinyoverflow.bookbinder.api.BookPage;
import me.tinyoverflow.bookbinder.api.ButtonStyle;
import me.tinyoverflow.bookbinder.api.widget.Badge;
import me.tinyoverflow.bookbinder.api.widget.Bar;
import me.tinyoverflow.bookbinder.api.widget.BookWidget;
import me.tinyoverflow.bookbinder.api.widget.Column;
import me.tinyoverflow.bookbinder.api.widget.Length;
import me.tinyoverflow.bookbinder.api.widget.Picture;
import me.tinyoverflow.bookbinder.api.widget.Row;
import me.tinyoverflow.bookbinder.api.widget.Spacer;
import me.tinyoverflow.bookbinder.api.widget.TextButton;
import me.tinyoverflow.bookbinder.api.widget.TextLine;
import me.tinyoverflow.bookbinder.api.widget.TextStyle;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/** Bars, a picture and badges. */
final class DisplayPages {
    private static final Identifier PANORAMA = Identifier.withDefaultNamespace("textures/gui/title/background/panorama_0.png");

    private int hearts = 14;
    private double loaded = .4;

    final BookPage left = BookPage.left(text("Bars"), new Column(4)
        .add(new Row(4)
            .add(new TextLine(text("Health")).setWidth(Length.FILL))
            .add(new TextLine(() -> text(hearts + " / 20")).setStyle(TextStyle.MUTED)))
        // What was lost stays white for a moment.
        .add(new Bar(() -> hearts / 20.0, () -> BookColor.RED).setShowsLoss(true).setHeight(Length.fixed(9)))
        .add(new Row(4)
            .add(button("Damage", () -> hearts = Math.max(0, hearts - 3)))
            .add(button("More", () -> hearts = Math.max(0, hearts - 9)))
            .add(button("Heal", () -> hearts = Math.min(20, hearts + 5))))
        .add(new Spacer(5))
        .add(new Row(4)
            .add(new TextLine(text("Progress")).setWidth(Length.FILL))
            .add(new TextLine(() -> text(Math.round(loaded * 100) + " %")).setStyle(TextStyle.MUTED)))
        .add(new Bar(() -> loaded, () -> loaded >= 1 ? BookColor.GREEN : BookColor.GOLD))
        .add(button("Continue", () -> loaded = loaded >= 1 ? 0 : Math.min(1, loaded + .2)).setWidth(Length.share(1, 2)))
        .add(new Spacer(5))
        .add(new TextLine(text("Colors")))
        .add(palette()));

    final BookPage right = BookPage.right(text("Picture and badges"), new Column(6)
        .add(new Picture(PANORAMA, 1024, 1024).setHeight(Length.fixed(101)))
        .add(badge("New chests", 3))
        .add(badge("Found", 128)));

    private static BookWidget palette() {
        var rows = new Column(4);
        var all = BookColor.PALETTE;
        for (int i = 0; i < all.size(); i += 2) {
            var row = new Row(4);
            for (int j = i; j < Math.min(i + 2, all.size()); j++) {
                var color = all.get(j);
                double value = 1 - j * .08;
                row.add(new Bar(() -> value, () -> color));
            }
            rows.add(row);
        }
        return rows;
    }

    private static BookWidget badge(String label, int count) {
        return new Row(4)
            .add(new TextLine(text(label)).setWidth(Length.FILL))
            .add(new Badge(() -> text(String.valueOf(count))));
    }

    /** All buttons in a row are equally wide. */
    private static BookWidget button(String label, Runnable click) {
        return new TextButton(text(label), ButtonStyle.NORMAL, click).setWidth(Length.FILL);
    }

    private static Component text(String text) {
        return Component.literal(text);
    }
}
