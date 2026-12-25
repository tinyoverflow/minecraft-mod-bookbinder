package me.tinyoverflow.bookbinder.api;

import java.util.Objects;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;

/** A short message of a mod, shown with {@link Toasts#show}. Immutable, every method returns a changed copy. */
public final class BookToast {
    private final String modId;
    private final Component title;
    private Component text = Component.empty();
    private ItemStack stack = ItemStack.EMPTY;
    private ItemLike item;
    private Identifier sprite;
    private double progress = -1;
    private String id;
    private boolean stays;

    private BookToast(String modId, Component title) {
        this.modId = Objects.requireNonNull(modId, "mod id");
        this.title = Objects.requireNonNull(title, "title");
    }

    /** The mod id lets players turn off the toasts of single mods. Colors and styles of the texts are ignored, the design decides. */
    public static BookToast of(String modId, Component title) {
        return new BookToast(modId, title);
    }

    private BookToast copy() {
        var copy = new BookToast(modId, title);
        copy.text = text;
        copy.stack = stack;
        copy.item = item;
        copy.sprite = sprite;
        copy.progress = progress;
        copy.id = id;
        copy.stays = stays;
        return copy;
    }

    /** Title and text are never shortened, the toast grows with them. */
    public BookToast text(Component text) {
        var copy = copy();
        copy.text = Objects.requireNonNull(text, "text");
        return copy;
    }

    /** Works at any time. Minecraft knows its items only after the first world was joined, before that the icon is left out. */
    public BookToast icon(ItemLike item) {
        var copy = copy();
        copy.item = Objects.requireNonNull(item, "item");
        copy.stack = ItemStack.EMPTY;
        copy.sprite = null;
        return copy;
    }

    /** For an item with special data. A stack can only be created after the first world was joined. */
    public BookToast icon(ItemStack stack) {
        var copy = copy();
        copy.stack = stack.copy();
        copy.item = null;
        copy.sprite = null;
        return copy;
    }

    /** A GUI sprite, drawn 16 x 16. */
    public BookToast icon(Identifier sprite) {
        var copy = copy();
        copy.sprite = Objects.requireNonNull(sprite, "sprite");
        copy.stack = ItemStack.EMPTY;
        copy.item = null;
        return copy;
    }

    /** Adds a bar from 0 to 1. At 1 it is drawn as done. */
    public BookToast progress(double share) {
        var copy = copy();
        copy.progress = Double.isNaN(share) ? 0 : Math.clamp(share, 0, 1);
        return copy;
    }

    /**
     * Showing a toast with the same id again updates it and restarts its time.
     * If it is already gone, it appears anew. Other mods can use the same id.
     */
    public BookToast id(String id) {
        var copy = copy();
        copy.id = id;
        return copy;
    }

    /**
     * Stays until it is updated without this or closed with {@link Toasts#close}. Needs an {@link #id}.
     * Always end it: it takes one of three places. Leaving the world removes it.
     */
    public BookToast stay() {
        var copy = copy();
        copy.stays = true;
        return copy;
    }

    public String getModId() { return modId; }
    public Component getTitle() { return title; }
    public Component getText() { return text; }
    /** A new stack, empty without an item or while Minecraft does not know its items yet. */
    public ItemStack getItem() {
        if (item == null) return stack.copy();
        return item.asItem().builtInRegistryHolder().areComponentsBound() ? new ItemStack(item) : ItemStack.EMPTY;
    }
    /** Null without a sprite. */
    public Identifier getSprite() { return sprite; }
    /** Negative without a bar. */
    public double getProgress() { return progress; }
    /** Null without an id. */
    public String getId() { return id; }
    public boolean isStaying() { return stays; }
}
