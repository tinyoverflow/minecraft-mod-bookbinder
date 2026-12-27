package me.tinyoverflow.bookbinder.api;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * A bar that consists of several colored parts next to each other, for example what is done and what is on the way.
 * It moves softly like a {@link ProgressBar}. Keep one object for each thing you show. Works in books, in the HUD and in the world.
 */
public final class SegmentedBar {
    /** @param share of the whole bar, from 0 to 1. What does not fit anymore is cut off */
    public record Segment(double share, BookColor color) {}

    /** One for the end of each segment. */
    private final List<ProgressBar> ends = new ArrayList<>();
    private BookColor[] colors = {};

    /** From left to right. The first ones appear at once. To keep the movement, use the same order again, with a share of 0 for what is empty. */
    public void setSegments(List<Segment> segments) {
        double end = 0;
        colors = new BookColor[segments.size()];
        while (ends.size() > segments.size()) ends.removeLast();
        for (int i = 0; i < colors.length; i++) {
            if (i == ends.size()) ends.add(new ProgressBar());
            double share = segments.get(i).share;
            end = Math.min(1, end + (Double.isNaN(share) ? 0 : Math.max(0, share)));
            ends.get(i).setValue(end);
            colors[i] = segments.get(i).color;
        }
    }

    /** Where each segment ends right now, from 0 to 1. */
    public List<Double> getShown() {
        return ends.stream().map(ProgressBar::getShown).toList();
    }

    /** At least 3 high. The light and dark edges are added to the colors. */
    public void draw(GuiGraphicsExtractor g, int x, int y, int w, int h) {
        double[] shown = new double[colors.length];
        for (int i = 0; i < shown.length; i++) {
            ends.get(i).tick();
            shown[i] = ends.get(i).getShown();
        }
        Skins.active().segments(g, x, y, w, h, shown, colors);
    }
}
