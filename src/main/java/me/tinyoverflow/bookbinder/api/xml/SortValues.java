package me.tinyoverflow.bookbinder.api.xml;

import java.util.Comparator;
import java.util.function.Function;
import net.minecraft.network.chat.Component;

/** Sorts by values of any kind, because a file does not say which. */
final class SortValues {
    private SortValues() {}

    /** Numbers by size, texts without looking at capital letters, enums and dates in their own order. Missing values come first. */
    static Comparator<Object> by(Function<Object, Object> value) {
        return (a, b) -> compare(value.apply(a), value.apply(b));
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    static int compare(Object a, Object b) {
        if (a == null || b == null) return a == b ? 0 : a == null ? -1 : 1;
        if (a instanceof Long x && b instanceof Long y) return x.compareTo(y);
        if (a instanceof Number x && b instanceof Number y) return Double.compare(x.doubleValue(), y.doubleValue());
        if (!(a instanceof String) && a instanceof Comparable x && a.getClass() == b.getClass()) return x.compareTo(b);
        return textOf(a).compareToIgnoreCase(textOf(b));
    }

    private static String textOf(Object value) {
        return value instanceof Component component ? component.getString() : String.valueOf(value);
    }
}
