package me.tinyoverflow.bookbinder.api;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.OptionalInt;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/** What a player searches for. Case and accents do not matter, every word has to occur. */
public final class SearchQuery {
    public static final SearchQuery EMPTY = new SearchQuery("", List.of());
    private static final Pattern SEPARATORS = Pattern.compile("[\\s_:/-]+");

    /** Part of a text, {@code end} is not included. */
    public record Range(int start, int end) {}

    /** Simplified text. {@code positions} leads from each character back to the original. */
    private record Plain(String text, int[] positions) {}

    private final String text;
    private final List<String> words;

    private SearchQuery(String text, List<String> words) {
        this.text = text;
        this.words = words;
    }

    public static SearchQuery of(String text) {
        return new SearchQuery(text, Stream.of(plain(text).text().split("\\s+")).filter(it -> !it.isEmpty()).toList());
    }

    /** What was typed, unchanged. */
    public String getText() {
        return text;
    }

    public boolean isEmpty() {
        return words.isEmpty();
    }

    /** Whether every word occurs in at least one of the texts. */
    public boolean matches(String... texts) {
        List<String> plain = Stream.of(texts).map(it -> plain(it).text()).toList();
        return words.stream().allMatch(word -> plain.stream().anyMatch(it -> it.contains(word)));
    }

    /** The parts of the text to highlight, in order and without overlaps. */
    public List<Range> marks(String text) {
        if (words.isEmpty()) return List.of();
        Plain plain = plain(text);
        List<Range> found = new ArrayList<>();
        for (String word : words) {
            for (int i = plain.text.indexOf(word); i >= 0; i = plain.text.indexOf(word, i + word.length())) {
                found.add(new Range(plain.positions[i], plain.positions[i + word.length()]));
            }
        }
        found.sort(Comparator.comparingInt(Range::start));
        List<Range> joined = new ArrayList<>();
        for (Range range : found) {
            Range last = joined.isEmpty() ? null : joined.getLast();
            if (last == null || range.start > last.end) joined.add(range);
            else joined.set(joined.size() - 1, new Range(last.start, Math.max(last.end, range.end)));
        }
        return joined;
    }

    /**
     * Like {@link #matches}, but forgives typos in words of four and more letters. Smaller is better: beginnings of words
     * come first, then other parts, then typos. Empty if a word does not occur.
     */
    public OptionalInt rate(String... texts) {
        List<String> plain = Stream.of(texts).map(it -> plain(it).text()).toList();
        int sum = 0;
        for (String word : words) {
            int best = Integer.MAX_VALUE;
            for (String text : plain) best = Math.min(best, rate(word, text));
            if (best == Integer.MAX_VALUE) return OptionalInt.empty();
            sum += best;
        }
        return OptionalInt.of(sum);
    }

    private static int rate(String word, String text) {
        if (text.startsWith(word)) return 0;
        String[] parts = SEPARATORS.split(text);
        for (String part : parts) if (part.startsWith(word)) return 0;
        if (text.contains(word)) return 1;
        int allowed = word.length() < 4 ? 0 : word.length() < 7 ? 1 : 2;
        int typos = Integer.MAX_VALUE;
        if (allowed > 0) for (String part : parts) typos = Math.min(typos, typos(word, part));
        return typos <= allowed ? 1 + typos : Integer.MAX_VALUE;
    }

    /** Changes that turn the word into any beginning of the other one. Swapped neighbors count as one. */
    private static int typos(String word, String other) {
        int[] beforeLast = null;
        int[] last = new int[other.length() + 1];
        for (int j = 0; j <= other.length(); j++) last[j] = j;
        for (int i = 1; i <= word.length(); i++) {
            int[] row = new int[other.length() + 1];
            row[0] = i;
            for (int j = 1; j <= other.length(); j++) {
                int replaced = last[j - 1] + (word.charAt(i - 1) == other.charAt(j - 1) ? 0 : 1);
                row[j] = Math.min(replaced, Math.min(last[j], row[j - 1]) + 1);
                if (beforeLast != null && j > 1 && word.charAt(i - 1) == other.charAt(j - 2) && word.charAt(i - 2) == other.charAt(j - 1)) {
                    row[j] = Math.min(row[j], beforeLast[j - 2] + 1);
                }
            }
            beforeLast = last;
            last = row;
        }
        int best = Integer.MAX_VALUE;
        for (int typos : last) best = Math.min(best, typos);
        return best;
    }

    private static Plain plain(String text) {
        var result = new StringBuilder();
        int[] positions = new int[text.length() * 2 + 1];
        for (int i = 0; i < text.length(); ) {
            int character = text.codePointAt(i);
            int next = i + Character.charCount(character);
            if (Character.getType(character) != Character.NON_SPACING_MARK) {
                int start = result.length();
                result.appendCodePoint(Character.toLowerCase(withoutAccent(character)));
                for (int k = start; k < result.length(); k++) positions[k] = i;
            }
            positions[result.length()] = next;
            i = next;
        }
        return new Plain(result.toString(), positions);
    }

    private static int withoutAccent(int character) {
        if (character < 0x80) return character;
        String parts = Normalizer.normalize(Character.toString(character), Normalizer.Form.NFD);
        int first = parts.codePointAt(0);
        boolean onlyAccents = parts.codePoints().skip(1).allMatch(it -> Character.getType(it) == Character.NON_SPACING_MARK);
        return onlyAccents ? first : character;
    }
}
