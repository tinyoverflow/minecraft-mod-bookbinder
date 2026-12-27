package me.tinyoverflow.bookbinder.internal;

import static me.tinyoverflow.bookbinder.internal.BookbinderClient.rgb;

import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Draws a progress bar. The 3D effect is calculated, so it works with every color. */
record BarColors(int frame, int ground, int lost) {
    void draw(GuiGraphicsExtractor g, int x, int y, int w, int h, double share, double lostShare, int color) {
        g.fill(x, y, x + w, y + h, frame);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, ground);
        g.fill(x + 1, y + 1, x + w - 1, y + 2, 0x2e000000);
        if (lostShare > share) part(g, x, y, h, (w - 2) * Math.min(1, lostShare), lost);
        if (share > 0) part(g, x, y, h, (w - 2) * Math.min(1, share), rgb(color));
    }

    /** Several colors with a thin line between them, so that similar ones are easy to tell apart too. */
    void segments(GuiGraphicsExtractor g, int x, int y, int w, int h, double[] ends, int[] colors) {
        draw(g, x, y, w, h, 0, 0, 0);
        // The longest one is at the bottom.
        for (int i = ends.length - 1; i >= 0; i--) {
            if (ends[i] <= 0) continue;
            double width = (w - 2) * Math.min(1, ends[i]);
            part(g, x, y, h, width, colors[i]);
            double start = i == 0 ? 0 : (w - 2) * Math.max(0, ends[i - 1]);
            // Too small for a line, or the other end of the bar
            if (width - start < 2 || width >= w - 2) continue;
            g.pose().pushMatrix();
            g.pose().translate((float) (x + width), y);
            g.fill(0, 1, 1, h - 1, frame);
            g.pose().popMatrix();
        }
    }

    /** Finer than whole GUI pixels, so slow bars do not jump. */
    static void part(GuiGraphicsExtractor g, int x, int y, int h, double width, int color) {
        g.pose().pushMatrix();
        g.pose().translate(x + 1, y);
        g.pose().scale((float) width, 1);
        g.fill(0, 1, 1, h - 1, color);
        g.fill(0, 1, 1, 2, 0x66ffffff);
        g.fill(0, h - 2, 1, h - 1, 0x59240c04);
        g.pose().popMatrix();
    }
}
