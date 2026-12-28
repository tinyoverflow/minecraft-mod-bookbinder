package me.tinyoverflow.bookbinder.internal;

import java.util.Arrays;

/** Gives an image another size. Every new pixel is the average of the old ones below it, so pixel art stays sharp in any size. */
final class PixelScaler {
    private PixelScaler() {}

    /** @param pixels alpha, red, green, blue, row by row */
    static int[] scale(int[] pixels, int width, int height, int newWidth, int newHeight) {
        var result = new int[newWidth * newHeight];
        var sum = new double[4];
        for (int y = 0; y < newHeight; y++) for (int x = 0; x < newWidth; x++) {
            double left = (double) x * width / newWidth;
            double right = (double) (x + 1) * width / newWidth;
            double top = (double) y * height / newHeight;
            double bottom = (double) (y + 1) * height / newHeight;
            Arrays.fill(sum, 0);
            for (int j = (int) top; j < Math.min(height, Math.ceil(bottom)); j++) for (int i = (int) left; i < Math.min(width, Math.ceil(right)); i++) {
                double part = (Math.min(right, i + 1) - Math.max(left, i)) * (Math.min(bottom, j + 1) - Math.max(top, j));
                int color = pixels[j * width + i];
                double alpha = (color >>> 24) * part;
                sum[3] += alpha;
                for (int k = 0; k < 3; k++) sum[k] += (color >> 8 * k & 0xff) * alpha;
            }
            int color = (int) Math.round(sum[3] / ((right - left) * (bottom - top))) << 24;
            // Transparent pixels have no color of their own.
            for (int k = 0; k < 3 && sum[3] > 0; k++) color |= (int) Math.round(sum[k] / sum[3]) << 8 * k;
            result[y * newWidth + x] = color;
        }
        return result;
    }
}
