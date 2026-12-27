package me.tinyoverflow.bookbinder.api;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.jetbrains.annotations.ApiStatus;

/**
 * Look of the book. Layout and behavior are the same in every design.
 * Only Bookbinder implements this, new versions add methods.
 */
@ApiStatus.NonExtendable
public interface BookSkin {
    /** Colors directly on the page. */
    SkinColors getPage();

    /** Colors on a {@link #listPanel}, which can have its own background. */
    SkinColors getList();

    Ink getField();

    int getFieldHint();

    /** Color of a slot, used to fade items. */
    int getSlotFill();

    /** Color of the amount on a faded slot. */
    int getSlotMuted();

    void background(GuiGraphicsExtractor g, int x, int y);

    void listPanel(GuiGraphicsExtractor g, int x, int y, int w, int h);

    /** 25 x 26, or 26 x 25 at the top and the bottom. */
    void tab(GuiGraphicsExtractor g, int x, int y, TabSide side, boolean active);

    void slot(GuiGraphicsExtractor g, int x, int y, boolean highlighted);

    void selection(GuiGraphicsExtractor g, int x, int y, int w, int h, boolean onList);

    void button(GuiGraphicsExtractor g, int x, int y, int w, int h, ButtonStyle style, ButtonState state);

    Ink label(ButtonStyle style, ButtonState state);

    void searchField(GuiGraphicsExtractor g, int x, int y, int w, int h);

    void scrollbar(GuiGraphicsExtractor g, int x, int y, int h, int thumbY, int thumbH);

    /** Loose sheet of paper with {@link #getPage} colors and a soft shadow. The number selects how it is crumpled. */
    default void note(GuiGraphicsExtractor g, int x, int y, int w, int h, int number) {
        noteShadow(g, x, y, w, h);
        sheet(g, x, y, w, h, number);
    }

    /** The shadow of a {@link #sheet}. */
    void noteShadow(GuiGraphicsExtractor g, int x, int y, int w, int h);

    /** Sheet of paper without a shadow, for piles. The number selects how it is crumpled. */
    void sheet(GuiGraphicsExtractor g, int x, int y, int w, int h, int number);

    /** The end of a sheet that is rolled up, 5 high, with a shadow below. */
    void roll(GuiGraphicsExtractor g, int x, int y, int w);

    /**
     * Progress bar without animation, see {@link ProgressBar}. {@code share} and {@code lost} go from 0 to 1,
     * the part between them is white.
     */
    void bar(GuiGraphicsExtractor g, int x, int y, int w, int h, double share, double lost, BookColor color);

    /** Bar with several colors, see {@link SegmentedBar}. {@code ends} says from 0 to 1 where each color ends, in ascending order. */
    void segments(GuiGraphicsExtractor g, int x, int y, int w, int h, double[] ends, BookColor[] colors);

    /** The shade of a color for this design, not transparent. */
    int getColor(BookColor color);

    /** Line around bars, pictures and other small things. */
    int getOutline();

    /** Covers a part of the book with the ground it is drawn on. {@code strength} goes from 0 to 1. Needs book coordinates. */
    void cover(GuiGraphicsExtractor g, int x, int y, int w, int h, BookGround ground, double strength);

    /** Color of a check mark. */
    int getYes();

    /** Color of a cross. */
    int getNo();

    /** Drawn over an entry below the mouse. */
    int getHover();

    /** Drawn behind text that was searched for. */
    int getMark();

    /** Slider, 10 high. {@code share} goes from 0 to 1. */
    void slider(GuiGraphicsExtractor g, int x, int y, int w, double share, boolean highlighted);
}
