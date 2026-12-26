package me.tinyoverflow.bookbinder.api.widget;

/** How the figure of an {@link EntityView} moves. */
public enum EntityMotion {
    STILL,
    /** Looks at the mouse, like the player in the inventory. */
    FOLLOW,
    /** Turns slowly by itself. It stands still if the player turned animations off. */
    SPIN,
    /** The player turns it with the mouse and zooms with the wheel. A double click puts it back. */
    DRAG
}
