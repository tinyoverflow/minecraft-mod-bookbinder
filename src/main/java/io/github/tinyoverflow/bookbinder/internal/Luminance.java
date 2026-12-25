package io.github.tinyoverflow.bookbinder.internal;

/** Measures pixels so that text stays readable on the textures of any resource pack. */
public final class Luminance {
    private Luminance() {}

    /** Average brightness from 0 to 255, weighted by opacity. 0 without visible pixels. */
    public static double averageLuminance(int[] argb) {
        double[] average = average(argb);
        return 0.30 * average[0] + 0.59 * average[1] + 0.11 * average[2];
    }

    /** Average color, always opaque. */
    public static int averageColor(int[] argb) {
        double[] average = average(argb);
        return 0xff << 24 | (int) Math.round(average[0]) << 16 | (int) Math.round(average[1]) << 8 | (int) Math.round(average[2]);
    }

    private static double[] average(int[] argb) {
        long weight = 0;
        double[] sums = new double[3];
        for (int pixel : argb) {
            int alpha = pixel >>> 24;
            weight += alpha;
            sums[0] += alpha * (pixel >> 16 & 0xff);
            sums[1] += alpha * (pixel >> 8 & 0xff);
            sums[2] += alpha * (pixel & 0xff);
        }
        for (int i = 0; i < 3; i++) sums[i] = weight == 0 ? 0 : sums[i] / weight;
        return sums;
    }
}
