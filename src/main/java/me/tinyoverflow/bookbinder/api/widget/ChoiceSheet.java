package me.tinyoverflow.bookbinder.api.widget;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;
import me.tinyoverflow.bookbinder.api.Area;
import me.tinyoverflow.bookbinder.api.BookIcon;
import me.tinyoverflow.bookbinder.internal.FoldSheet;
import net.minecraft.network.chat.Component;

/** The note that {@link ChoiceRow} unfolds, for a widget of your own. Return it from {@link BookWidget#getOverlay} and open it with a click. */
public final class ChoiceSheet {
    private ChoiceSheet() {}

    /**
     * It closes after a choice.
     *
     * @param anchor the sheet starts at its top
     * @param align which edge it has in common with the anchor
     * @param values read all the time, so return the same list while nothing changes
     * @param line a second line for every choice, null for none
     * @param chosen which ones have a check mark
     */
    public static <T> BookOverlay of(Supplier<Area> anchor, Align align, Supplier<List<T>> values, Function<T, Component> name,
                                     Function<T, Component> line, Predicate<T> chosen, Consumer<T> choose) {
        var sheet = new FoldSheet(anchor, () -> values.get().size(), i -> name.apply(values.get().get(i)).getString(),
            i -> chosen.test(values.get().get(i)) ? BookIcon.CHECK : null, i -> choose.accept(values.get().get(i)), false).setAlign(align);
        return line == null ? sheet : sheet.setLine(i -> line.apply(values.get().get(i)).getString());
    }
}
