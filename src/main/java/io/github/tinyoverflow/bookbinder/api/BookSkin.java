package io.github.tinyoverflow.bookbinder.api;

import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Look of the book. Layout and behavior are the same in every design. */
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

    void tab(GuiGraphicsExtractor g, int x, int y, boolean active);

    void slot(GuiGraphicsExtractor g, int x, int y, boolean highlighted);

    void selection(GuiGraphicsExtractor g, int x, int y, int w, int h, boolean onList);

    void button(GuiGraphicsExtractor g, int x, int y, int w, int h, ButtonStyle style, ButtonState state);

    Ink label(ButtonStyle style, ButtonState state);

    void searchField(GuiGraphicsExtractor g, int x, int y, int w, int h);

    void scrollbar(GuiGraphicsExtractor g, int x, int y, int h, int thumbY, int thumbH);
}
