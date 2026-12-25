package me.tinyoverflow.bookbinder.internal;

/** Pages from files compare it to know whether they are out of date. */
public final class Reloads {
    /** Goes up when the resources were loaded again. */
    public static volatile int count;

    private Reloads() {}
}
