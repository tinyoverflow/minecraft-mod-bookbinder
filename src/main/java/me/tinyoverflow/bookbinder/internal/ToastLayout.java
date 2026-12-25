package me.tinyoverflow.bookbinder.internal;

import java.util.List;
import java.util.function.ToIntFunction;
import me.tinyoverflow.bookbinder.api.TextLayout;

/** Where everything is on a toast. The width is fixed, the height follows the text. */
public record ToastLayout(List<String> title, List<String> text, int textX, int textY, int barY, int height) {
    static final int PADDING = 8;
    static final int LINE = 10;
    static final int TITLE_Y = 7;

    static ToastLayout of(String title, String text, boolean icon, boolean bar, ToIntFunction<String> width) {
        int textX = icon ? 30 : PADDING;
        int maxWidth = ToastPosition.WIDTH - textX - PADDING;
        var titleLines = TextLayout.wrap(title, maxWidth, width);
        var textLines = TextLayout.wrap(text, maxWidth, width);
        int textY = PADDING + titleLines.size() * LINE;
        int end = textY + textLines.size() * LINE;
        int height = bar ? end + 14 : end + 4;
        return new ToastLayout(titleLines, textLines, textX, textY, end + 1, icon ? Math.max(32, height) : height);
    }
}
