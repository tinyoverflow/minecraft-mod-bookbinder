package me.tinyoverflow.bookbinder.internal;

import static me.tinyoverflow.bookbinder.internal.BookbinderClient.rgb;

import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Draws a progress bar with a slight 3D effect. */
record BarColors(int frame, int ground, int lost, int progress, int done) {
    void draw(GuiGraphicsExtractor g, int x, int y, int w, int h, double share, double lostShare, int color) {
        g.fill(x, y, x + w, y + h, frame);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, ground);
        g.fill(x + 1, y + 1, x + w - 1, y + 2, 0x2e000000);
        if (lostShare > share) part(g, x, y, (w - 2) * lostShare, 1, h - 1, lost);
        if (share <= 0) return;
        double width = (w - 2) * Math.min(1, share);
        part(g, x, y, width, 1, h - 1, rgb(color));
        part(g, x, y, width, 1, 2, 0x59ffffff);
        part(g, x, y, width, h - 2, h - 1, 0x47000000);
    }

    /** Finer than whole GUI pixels, so slow bars do not jump. */
    private static void part(GuiGraphicsExtractor g, int x, int y, double width, int top, int bottom, int color) {
        g.pose().pushMatrix();
        g.pose().translate(x + 1, y);
        g.pose().scale((float) width, 1);
        g.fill(0, top, 1, bottom, color);
        g.pose().popMatrix();
    }
}
