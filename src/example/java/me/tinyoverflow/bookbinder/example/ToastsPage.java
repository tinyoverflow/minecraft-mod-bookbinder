package me.tinyoverflow.bookbinder.example;

import me.tinyoverflow.bookbinder.api.BookPage;
import me.tinyoverflow.bookbinder.api.BookToast;
import me.tinyoverflow.bookbinder.api.ButtonStyle;
import me.tinyoverflow.bookbinder.api.Toasts;
import me.tinyoverflow.bookbinder.api.widget.BookWidget;
import me.tinyoverflow.bookbinder.api.widget.Column;
import me.tinyoverflow.bookbinder.api.widget.Length;
import me.tinyoverflow.bookbinder.api.widget.TextButton;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** A button for every kind of toast. */
final class ToastsPage {
    private static final String MOD = "bookbinder-example";

    final BookPage page = BookPage.right(Component.literal("Toasts"), new Column(7)
        .add(button("Simple", ToastsPage::simple))
        .add(button("Long text", ToastsPage::longText))
        .add(button("Five at once", ToastsPage::fiveAtOnce))
        .add(button("Same id", this::sameId))
        .add(button("Loading", ToastsPage::loading))
        .add(button("Close \"Same id\"", () -> Toasts.close(MOD, "counter"))));
    private int count;

    private static BookWidget button(String label, Runnable click) {
        return new TextButton(Component.literal(label), ButtonStyle.NORMAL, click).setWidth(Length.FILL);
    }

    private static BookToast toast(String title, String text) {
        return BookToast.of(MOD, Component.literal(title)).text(Component.literal(text));
    }

    private static void simple() {
        Toasts.show(toast("Chest remembered", "It is in the book now.").icon(Items.WRITABLE_BOOK));
    }

    private static void longText() {
        Toasts.show(toast("Some chests could not be stored", "Titles and texts are never cut off. They are broken into lines and the toast grows with them."));
    }

    /** Three are visible, the others wait. */
    private static void fiveAtOnce() {
        for (int i = 1; i <= 5; i++) Toasts.show(toast("Message " + i, "Of five").icon(new ItemStack(Items.PAPER, i)));
    }

    /** With an id the toast is updated instead of adding another one. */
    private void sameId() {
        count++;
        Toasts.show(toast("Redstone stored", count == 1 ? "Once" : count + " times").icon(Items.REDSTONE).id("counter"));
    }

    /** Stays while something is loading. Toasts can be shown from any thread. */
    private static void loading() {
        Thread.ofVirtual().start(() -> {
            var toast = toast("Loading recipes", "Please wait").icon(Items.KNOWLEDGE_BOOK).id("loading");
            try {
                for (int i = 0; i < 10; i++) {
                    Toasts.show(toast.progress(i / 10.0).stay());
                    Thread.sleep(200);
                }
                Toasts.show(toast.text(Component.literal("Done")).progress(1));
            } catch (InterruptedException e) {
                // Whatever happens, never leave a toast behind that stays.
                Toasts.close(MOD, "loading");
            }
        });
    }
}
