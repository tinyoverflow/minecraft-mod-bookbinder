package me.tinyoverflow.bookbinder.internal;

import java.util.List;
import me.tinyoverflow.bookbinder.api.Area;
import me.tinyoverflow.bookbinder.api.ButtonStyle;
import me.tinyoverflow.bookbinder.api.Pen;
import me.tinyoverflow.bookbinder.api.TextLayout;
import me.tinyoverflow.bookbinder.api.widget.BookOverlay;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

/** A question in the middle of the book. Only a click on its button confirms it. */
public final class ConfirmSheet extends BookOverlay {
    private static final int WIDTH = 180;
    private static final int MAX_LINES = 14;

    private final Component question;
    private final Component explanation;
    private final Component confirm;
    private final Runnable action;
    private List<String> lines = List.of();

    public ConfirmSheet(Component question, Component explanation, Component confirm, Runnable action) {
        this.question = question;
        this.explanation = explanation;
        this.confirm = confirm;
        this.action = action;
    }

    @Override
    protected void opened() {
        lines = TextLayout.wrap(explanation.getString(), WIDTH - 20, Minecraft.getInstance().font::width).stream().limit(MAX_LINES).toList();
        int height = 62 + lines.size() * 10;
        setArea(new Area((BookLayout.WIDTH - WIDTH) / 2, (BookLayout.HEIGHT - height) / 2, WIDTH, height));
    }

    @Override
    public boolean dims() {
        return true;
    }

    private Area cancelButton() { return new Area(getArea().x() + 10, getArea().y() + getArea().h() - 27, 77, 17); }
    private Area confirmButton() { return new Area(getArea().x() + 93, getArea().y() + getArea().h() - 27, 77, 17); }

    @Override
    public void draw(Pen pen, float delta) {
        Area area = getArea();
        // Unfolds from the middle.
        int height = (int) Math.round(area.h() * getProgress());
        if (height < 2) return;
        int y = area.y() + (area.h() - height) / 2;
        pen.getSkin().note(pen.getGraphics(), area.x(), y, area.w(), height, 3);
        pen.clip(new Area(area.x(), y, area.w(), height), () -> drawContent(pen));
    }

    private void drawContent(Pen pen) {
        Area area = getArea();
        var colors = pen.getSkin().getPage();
        int center = area.x() + area.w() / 2;
        pen.textCenter(TextLayout.fit(question.getString(), WIDTH - 16, pen::measure), center, area.y() + 11, colors.heading(), colors.shadow());
        int y = area.y() + 27;
        for (String line : lines) {
            pen.textCenter(line, center, y, colors.text(), colors.shadow());
            y += 10;
        }
        pen.button(cancelButton(), CommonComponents.GUI_CANCEL.getString());
        pen.button(confirmButton(), confirm.getString(), ButtonStyle.PRIMARY, true);
    }

    @Override
    public boolean click(double x, double y, boolean doubleClick) {
        boolean confirmed = confirmButton().contains(x, y);
        if (!confirmed && !cancelButton().contains(x, y)) return false;
        close();
        if (confirmed) action.run();
        return true;
    }
}
