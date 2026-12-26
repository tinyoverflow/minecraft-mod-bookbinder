package me.tinyoverflow.bookbinder.api.widget;

import me.tinyoverflow.bookbinder.api.Area;
import me.tinyoverflow.bookbinder.api.Pen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

/** A picture with a thin frame. It fills the area, what is too much is cut off on both sides. */
public final class Picture extends BookWidget {
    private final Identifier texture;
    private final int textureWidth;
    private final int textureHeight;

    public Picture(Identifier texture, int textureWidth, int textureHeight) {
        this(new Area(0, 0, 0, 0), texture, textureWidth, textureHeight);
        setWidth(Length.FILL);
        setHeight(Length.FILL);
    }

    /** @param texture the file, for example {@code my-mod:textures/gui/picture.png} */
    public Picture(Area area, Identifier texture, int textureWidth, int textureHeight) {
        super(area);
        this.texture = texture;
        this.textureWidth = textureWidth;
        this.textureHeight = textureHeight;
    }

    @Override
    public int getContentWidth() {
        int own = super.getContentWidth();
        return own > 0 ? own : Math.min(textureWidth + 2, 100);
    }

    /** With {@link Length#CONTENT} as height nothing is cut off. */
    @Override
    public int getContentHeight(int width) {
        int own = super.getContentHeight(width);
        return own > 0 ? own : Math.round((float) (width - 2) * textureHeight / textureWidth) + 2;
    }

    @Override
    public int getMinWidth() { return 20; }

    /** Usually it takes the space that is left, so it can become very low. */
    @Override
    public int getMinHeight(int width) { return Math.min(40, getContentHeight(width)); }

    @Override
    public void draw(Pen pen, float delta) {
        Area area = getArea();
        int w = area.w() - 2;
        int h = area.h() - 2;
        int width = Math.min(textureWidth, Math.round((float) textureHeight * w / h));
        int height = Math.min(textureHeight, Math.round((float) textureWidth * h / w));
        var g = pen.getGraphics();
        g.fill(area.x(), area.y(), area.x() + area.w(), area.y() + area.h(), pen.getSkin().getOutline());
        g.blit(RenderPipelines.GUI_TEXTURED, texture, area.x() + 1, area.y() + 1, (textureWidth - width) / 2f, (textureHeight - height) / 2f, w, h, width, height, textureWidth, textureHeight);
    }
}
