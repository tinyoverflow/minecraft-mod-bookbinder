package io.github.tinyoverflow.bookbinder.api;

/** Text colors on one background. {@code line} separates headings from the content. */
public record SkinColors(int heading, int text, int muted, int number, int line, boolean shadow) {}
