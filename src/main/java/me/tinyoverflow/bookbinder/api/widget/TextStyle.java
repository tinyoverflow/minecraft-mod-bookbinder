package me.tinyoverflow.bookbinder.api.widget;

import me.tinyoverflow.bookbinder.api.SkinColors;

/** What a text is for. The design decides about its color. */
public enum TextStyle {
    HEADING, NORMAL, MUTED,
    /** For amounts. */
    NUMBER;

    int color(SkinColors colors) {
        return switch (this) {
            case HEADING -> colors.heading();
            case NORMAL -> colors.text();
            case MUTED -> colors.muted();
            case NUMBER -> colors.number();
        };
    }
}
