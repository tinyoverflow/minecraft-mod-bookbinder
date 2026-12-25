package io.github.tinyoverflow.bookbinder.api;

import java.util.ArrayList;
import java.util.List;
import java.util.function.ToIntFunction;

/** Makes text fit a given width. {@code width} measures a text, usually {@link Pen#measure}. */
public final class TextLayout {
    private static final String ELLIPSIS = "…";

    private TextLayout() {}

    /** Shortens the text to {@code maxWidth} and appends an ellipsis if needed. */
    public static String fit(String text, int maxWidth, ToIntFunction<String> width) {
        if (width.applyAsInt(text) <= maxWidth) return text;
        int end = text.length();
        while (end > 0) {
            end = text.offsetByCodePoints(end, -1);
            String candidate = text.substring(0, end).stripTrailing() + ELLIPSIS;
            if (width.applyAsInt(candidate) <= maxWidth) return candidate;
        }
        return "";
    }

    /** Breaks the text at spaces. What does not fit into {@code maxLines} is shortened. */
    public static List<String> wrap(String text, int maxWidth, ToIntFunction<String> width, int maxLines) {
        List<String> lines = new ArrayList<>();
        String rest = text.strip();
        while (!rest.isEmpty() && lines.size() < maxLines - 1 && width.applyAsInt(rest) > maxWidth) {
            int end = -1;
            int space = rest.indexOf(' ');
            while (space >= 0 && width.applyAsInt(rest.substring(0, space)) <= maxWidth) {
                end = space;
                space = rest.indexOf(' ', space + 1);
            }
            if (end < 0) break;
            lines.add(rest.substring(0, end));
            rest = rest.substring(end).stripLeading();
        }
        if (!rest.isEmpty()) lines.add(fit(rest, maxWidth, width));
        return lines;
    }
}
