package me.tinyoverflow.bookbinder.api.selection;

import java.util.Objects;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Predicate;
import me.tinyoverflow.bookbinder.internal.selection.SelectionTool;
import net.minecraft.network.chat.Component;

/**
 * Lets the player mark out a box of blocks in the world. They choose two corners and the height, and then pull at the handles until it fits.
 * Or they place something with a fixed size, see {@link #placing}. Starts with {@link #start}, and there is only one at a time. Immutable, every method that changes something returns a changed copy.
 *
 * <p>Damage, another world, or something else that takes the camera ends it. Then neither {@link #onDone} nor {@link #onCancel} is called.
 */
public final class Selection {
    private final Component title;
    private BlockBox box;
    private BlockBox previous;
    private Placement placement;
    private boolean flies = true;
    private Predicate<BlockBox> rule = it -> true;
    private BooleanSupplier wanted = () -> true;
    private Consumer<BlockBox> onDone = it -> {};
    private Runnable onCancel = () -> {};
    private Consumer<Placement> onChange = it -> {};
    private Consumer<Placement> onPlaced = it -> {};

    private Selection(Component title) {
        this.title = Objects.requireNonNull(title, "title");
    }

    /** The title says what the box is for. It is the first line of the note at the top of the screen, and shortened if it is too long. */
    public static Selection of(Component title) {
        return new Selection(title);
    }

    private Selection copy() {
        var copy = new Selection(title);
        copy.box = box;
        copy.previous = previous;
        copy.placement = placement;
        copy.flies = flies;
        copy.rule = rule;
        copy.wanted = wanted;
        copy.onDone = onDone;
        copy.onCancel = onCancel;
        copy.onChange = onChange;
        copy.onPlaced = onPlaced;
        return copy;
    }

    /** Skips the corners, the player pulls at this box from the start. See {@link #isInReach}. */
    public Selection box(BlockBox box) {
        var copy = copy();
        copy.box = Objects.requireNonNull(box, "box");
        return copy;
    }

    /**
     * Skips the corners, and the player places something with a fixed size: a grip in the middle moves it, a ring turns it, and the other handles cut something off.
     * Draw it yourself, {@link #onChange} says where. The result comes with {@link #onPlaced}.
     */
    public Selection placing(Placement placement) {
        var copy = copy();
        copy.placement = Objects.requireNonNull(placement, "placement");
        return copy;
    }

    /** What the new box replaces. It can be seen until the player has chosen the first corner. Null if there is nothing. */
    public Selection previous(BlockBox previous) {
        var copy = copy();
        copy.previous = previous;
        return copy;
    }

    /** Whether the view leaves the player and flies, which is the default. Otherwise they choose on foot. */
    public Selection flying(boolean flies) {
        var copy = copy();
        copy.flies = flies;
        return copy;
    }

    /** Boxes that this rejects are too large, and the player cannot choose them. Asked in every frame, so it has to be fast. */
    public Selection allow(Predicate<BlockBox> rule) {
        var copy = copy();
        copy.rule = Objects.requireNonNull(rule, "rule");
        return copy;
    }

    /** Asked in every tick. As soon as it is false, the selection ends. */
    public Selection whileTrue(BooleanSupplier wanted) {
        var copy = copy();
        copy.wanted = Objects.requireNonNull(wanted, "wanted");
        return copy;
    }

    /** Called with the box when the player applies it. The view is back at the player then, and a screen can be opened. */
    public Selection onDone(Consumer<BlockBox> onDone) {
        var copy = copy();
        copy.onDone = Objects.requireNonNull(onDone, "onDone");
        return copy;
    }

    /** Only with {@link #placing}. Called when it starts, and each time the player has moved, turned or cut it. */
    public Selection onChange(Consumer<Placement> onChange) {
        var copy = copy();
        copy.onChange = Objects.requireNonNull(onChange, "onChange");
        return copy;
    }

    /** Only with {@link #placing}. Like {@link #onDone}, but it also knows how the box is turned and what was cut off. */
    public Selection onPlaced(Consumer<Placement> onPlaced) {
        var copy = copy();
        copy.onPlaced = Objects.requireNonNull(onPlaced, "onPlaced");
        return copy;
    }

    /** Called when the player presses Escape. */
    public Selection onCancel(Runnable onCancel) {
        var copy = copy();
        copy.onCancel = Objects.requireNonNull(onCancel, "onCancel");
        return copy;
    }

    /** Closes the screen and begins. Ends the one that is running. Only in a world, and from the thread of the game. */
    public void start() { SelectionTool.start(this); }

    /** The one that is running, null if there is none. Also those of other mods, so hide what would be in the way. */
    public static Selection getActive() { return SelectionTool.getSelection(); }

    /** Ends the one that is running, if there is one. Nothing is called. */
    public static void stop() { SelectionTool.stop(); }

    /** Whether the player is close enough to a box to pull at it. */
    public static boolean isInReach(BlockBox box) { return SelectionTool.isInReach(box); }

    public Component getTitle() { return title; }
    /** Null if the player starts with the corners. */
    public BlockBox getBox() { return box; }
    public BlockBox getPrevious() { return previous; }
    /** Null if it is not about something with a fixed size. */
    public Placement getPlacement() { return placement; }
    public boolean isFlying() { return flies; }
    public boolean allows(BlockBox box) { return rule.test(box); }
    public boolean isWanted() { return wanted.getAsBoolean(); }
    public Consumer<BlockBox> getOnDone() { return onDone; }
    public Runnable getOnCancel() { return onCancel; }
    public Consumer<Placement> getOnChange() { return onChange; }
    public Consumer<Placement> getOnPlaced() { return onPlaced; }
}
