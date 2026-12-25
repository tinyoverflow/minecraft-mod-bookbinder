package me.tinyoverflow.bookbinder.internal;

import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Draws a progress bar with a slight 3D effect. */
record BarColors(int frame, int ground, int fill, int done) {
    private static final int HEIGHT = 6;

    void draw(GuiGraphicsExtractor g, int x, int y, int w, double share, boolean isDone) {
        g.fill(x, y, x + w, y + HEIGHT, frame);
        g.fill(x + 1, y + 1, x + w - 1, y + HEIGHT - 1, ground);
        g.fill(x + 1, y + 1, x + w - 1, y + 2, 0x2e000000);
        int end = x + 1 + (int) Math.round((w - 2) * Math.clamp(share, 0, 1));
        g.fill(x + 1, y + 1, end, y + HEIGHT - 1, isDone ? done : fill);
        g.fill(x + 1, y + 1, end, y + 2, 0x59ffffff);
        g.fill(x + 1, y + HEIGHT - 2, end, y + HEIGHT - 1, 0x47000000);
    }
}
