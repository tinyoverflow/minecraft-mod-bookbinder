package me.tinyoverflow.bookbinder.internal;

import java.util.OptionalInt;
import java.util.regex.Pattern;

/** A color as hue, saturation and value, each from 0 to 1. */
public record Hsv(double hue, double saturation, double value) {
    private static final Pattern HEX = Pattern.compile("#?([0-9a-fA-F]{6})");

    public static Hsv of(int rgb) {
        double r = (rgb >> 16 & 0xff) / 255.0;
        double g = (rgb >> 8 & 0xff) / 255.0;
        double b = (rgb & 0xff) / 255.0;
        double max = Math.max(r, Math.max(g, b));
        double range = max - Math.min(r, Math.min(g, b));
        double hue = range == 0 ? 0 : max == r ? (g - b) / range : max == g ? 2 + (b - r) / range : 4 + (r - g) / range;
        return new Hsv((hue / 6 + 1) % 1, max == 0 ? 0 : range / max, max);
    }

    public int rgb() {
        return part(5) << 16 | part(3) << 8 | part(1);
    }

    private int part(int n) {
        double k = (n + hue * 6) % 6;
        return (int) Math.round(255 * (value - value * saturation * Math.max(0, Math.min(1, Math.min(k, 4 - k)))));
    }

    public static OptionalInt parse(String hex) {
        var matcher = HEX.matcher(hex.trim());
        return matcher.matches() ? OptionalInt.of(Integer.parseInt(matcher.group(1), 16)) : OptionalInt.empty();
    }

    public static String hex(int rgb) {
        return String.format("#%06X", rgb & 0xffffff);
    }
}
