package me.tinyoverflow.bookbinder.internal;

import java.util.function.BooleanSupplier;
import java.util.function.LongSupplier;
import net.minecraft.util.Util;

/** Time for everything that moves in a book. */
public final class BookClock {
    /** Milliseconds, replaced by tests. */
    public static LongSupplier millis = Util::getMillis;

    /** What the player has chosen for all mods, replaced by tests. */
    public static BooleanSupplier animated = () -> true;

    /** Whether notes unfold instead of fading in, for all mods too. */
    public static BooleanSupplier unfolds = () -> false;

    private BookClock() {}

    /** Starts and ends softly. Everything outside of 0 to 1 is limited. */
    public static double ease(double share) {
        double q = Math.clamp(share, 0, 1);
        return q * q * (3 - 2 * q);
    }
}
