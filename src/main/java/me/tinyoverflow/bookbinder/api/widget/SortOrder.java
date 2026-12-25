package me.tinyoverflow.bookbinder.api.widget;

/** How the player wants entries to be sorted. {@code field} is the index in the list of fields. */
public record SortOrder(int field, boolean descending) {}
