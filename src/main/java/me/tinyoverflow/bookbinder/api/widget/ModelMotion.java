package me.tinyoverflow.bookbinder.api.widget;

/** How the figure of a {@link ModelView} moves. */
public enum ModelMotion {
    STILL,
    /** Looks at the mouse, like the player in the inventory. Blocks and items turn towards it. */
    FOLLOW,
    /** Turns slowly by itself. It stands still if the player turned animations off. */
    SPIN,
    /** The player turns it with the mouse and zooms with the wheel. A double click puts it back. */
    DRAG
}
