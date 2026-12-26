package me.tinyoverflow.bookbinder.api.widget;

/** Which part of a figure an {@link EntityView} shows. */
public enum EntityCrop {
    BODY,
    /** Close to the head. Those without one, like slimes, are shown completely. */
    HEAD
}
