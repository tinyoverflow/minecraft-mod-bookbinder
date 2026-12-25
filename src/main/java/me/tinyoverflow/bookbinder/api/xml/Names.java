package me.tinyoverflow.bookbinder.api.xml;

import java.util.Collection;
import java.util.TreeSet;

/** Helps with typos. */
final class Names {
    private Names() {}

    /** The end of a message: what was probably meant, or everything that is possible. */
    static String suggest(String wrong, Collection<String> known) {
        String best = null;
        int least = Math.max(2, wrong.length() / 3) + 1;
        for (String name : new TreeSet<>(known)) {
            int distance = distance(wrong.toLowerCase(java.util.Locale.ROOT), name.toLowerCase(java.util.Locale.ROOT));
            if (distance >= least) continue;
            least = distance;
            best = name;
        }
        if (best != null) return ". Did you mean \"" + best + "\"?";
        return known.isEmpty() ? "" : ". Possible: " + String.join(", ", new TreeSet<>(known));
    }

    private static int distance(String a, String b) {
        int[] before = new int[b.length() + 1];
        for (int j = 0; j < before.length; j++) before[j] = j;
        for (int i = 1; i <= a.length(); i++) {
            int[] now = new int[b.length() + 1];
            now[0] = i;
            for (int j = 1; j < now.length; j++) {
                now[j] = Math.min(Math.min(now[j - 1], before[j]) + 1, before[j - 1] + (a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1));
            }
            before = now;
        }
        return before[b.length()];
    }
}
