package me.tinyoverflow.bookbinder.api.widget;

import java.util.function.Supplier;
import me.tinyoverflow.bookbinder.api.Area;
import me.tinyoverflow.bookbinder.api.Pen;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/** Small red label with a number or a word. */
public final class Badge extends BookWidget {
    private final Supplier<Component> text;

    public Badge(Supplier<Component> text) {
        super(new Area(0, 0, 0, 11));
        this.text = text;
    }

    @Override
    public int getContentWidth() {
        return Minecraft.getInstance().font.width(text.get().getString()) + 7;
    }

    @Override
    public void draw(Pen pen, float delta) {
        pen.badge(text.get().getString(), getArea().x() + getArea().w(), getArea().y());
    }
}
