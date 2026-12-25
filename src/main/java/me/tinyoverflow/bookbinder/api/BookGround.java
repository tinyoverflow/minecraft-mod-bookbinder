package me.tinyoverflow.bookbinder.api;

/** What something is drawn on. The edges of a {@link ScrollArea} fade into it. */
public enum BookGround {
    PAGE,
    /** On {@link BookSkin#listPanel}. */
    LIST,
    /** On {@link BookSkin#note}. */
    NOTE
}
