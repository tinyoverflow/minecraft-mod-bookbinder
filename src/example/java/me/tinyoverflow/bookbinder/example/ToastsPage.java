package me.tinyoverflow.bookbinder.example;

import java.util.List;
import me.tinyoverflow.bookbinder.api.Area;
import me.tinyoverflow.bookbinder.api.BookPage;
import me.tinyoverflow.bookbinder.api.BookToast;
import me.tinyoverflow.bookbinder.api.Pen;
import me.tinyoverflow.bookbinder.api.Toasts;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** A button for every kind of toast. */
final class ToastsPage implements BookPage {
    private static final String MOD = "bookbinder-example";

    private record Example(String label, Runnable action) {
        Area area(int index) {
            return new Area(210, 34 + index * 24, 172, 17);
        }
    }

    private final List<Example> examples = List.of(
        new Example("Simple", ToastsPage::simple),
        new Example("Long text", ToastsPage::longText),
        new Example("Five at once", ToastsPage::fiveAtOnce),
        new Example("Same id", this::sameId),
        new Example("Loading", ToastsPage::loading),
        new Example("Close \"Same id\"", () -> Toasts.close(MOD, "counter")));
    private int count;

    private static BookToast toast(String title, String text) {
        return BookToast.of(MOD, Component.literal(title)).text(Component.literal(text));
    }

    private static void simple() {
        Toasts.show(toast("Chest remembered", "It is in the book now.").icon(new ItemStack(Items.WRITABLE_BOOK)));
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
        Toasts.show(toast("Redstone stored", count == 1 ? "Once" : count + " times").icon(new ItemStack(Items.REDSTONE)).id("counter"));
    }

    /** Stays while something is loading. Toasts can be shown from any thread. */
    private static void loading() {
        Thread.ofVirtual().start(() -> {
            var toast = toast("Loading recipes", "Please wait").icon(new ItemStack(Items.KNOWLEDGE_BOOK)).id("loading");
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

    @Override
    public void draw(Pen pen, float delta) {
        pen.heading("Toasts", 296);
        for (int i = 0; i < examples.size(); i++) pen.button(examples.get(i).area(i), examples.get(i).label());
    }

    @Override
    public boolean click(double x, double y, boolean doubleClick) {
        for (int i = 0; i < examples.size(); i++) {
            if (examples.get(i).area(i).contains(x, y)) {
                examples.get(i).action().run();
                return true;
            }
        }
        return false;
    }
}
