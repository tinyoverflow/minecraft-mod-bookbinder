package io.github.tinyoverflow.bookbinder.api;

import java.util.function.BooleanSupplier;
import net.minecraft.client.gui.components.EditBox;

/**
 * A text field in the book. The page draws it, the book takes care of mouse and keyboard.
 *
 * @param area where a click reaches the field, can be larger than the box
 * @param visible whether the field can be used at the moment
 * @param home gets the focus when its tab opens and keeps it when the player clicks elsewhere
 */
public record BookField(EditBox box, Area area, BooleanSupplier visible, boolean home) {}
