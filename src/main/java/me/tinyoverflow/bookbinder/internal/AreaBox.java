package me.tinyoverflow.bookbinder.internal;

import com.mojang.blaze3d.platform.cursor.CursorTypes;
import java.util.function.Consumer;
import me.tinyoverflow.bookbinder.api.Area;
import me.tinyoverflow.bookbinder.api.Pen;
import me.tinyoverflow.bookbinder.api.ScrollArea;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.IMEPreeditOverlay;
import net.minecraft.client.gui.components.MultilineTextField;
import net.minecraft.client.gui.components.TextCursorUtils;
import net.minecraft.client.gui.components.Whence;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.PreeditEvent;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;

/** Text with several lines. Minecraft's own field cannot change its width and brings its own scroll bar. */
public final class AreaBox extends AbstractWidget {
    public static final int LINE = 10;
    /** Minecraft counts with it when it looks for the line below the mouse. */
    private static final double MINECRAFT_LINE = 9;

    /** The parts of a line are only visible in a subclass. */
    private static final class Lines extends MultilineTextField {
        private final int width;

        private Lines(Font font, int width) {
            super(font, width);
            this.width = width;
        }

        private int start(int line) { return getLineView(line).beginIndex(); }
        private int end(int line) { return getLineView(line).endIndex(); }
        private int selectionStart() { return getSelected().beginIndex(); }
        private int selectionEnd() { return getSelected().endIndex(); }
    }

    private final Font font = Minecraft.getInstance().font;
    private final ScrollArea scroll;
    private final Consumer<String> changed;
    private final Runnable left;
    private int maxLength = MultilineTextField.NO_LIMIT;
    private Lines lines = new Lines(font, 100);
    private IMEPreeditOverlay preedit;
    private long focusedAt;

    /** @param changed called when the player types
     *  @param left called when it loses the focus */
    public AreaBox(Component name, ScrollArea scroll, Consumer<String> changed, Runnable left) {
        super(0, 0, 10, 10, name);
        this.scroll = scroll;
        this.changed = changed;
        this.left = left;
        listen();
    }

    private void listen() {
        lines.setValueListener(changed);
        lines.setCursorListener(this::cursorMoved);
    }

    public void setMaxLength(int maxLength) {
        this.maxLength = maxLength;
        lines.setCharacterLimit(maxLength);
        if (getValue().length() > maxLength) setValue(getValue());
    }

    public String getValue() {
        return lines.value();
    }

    /** Does not call the listener. */
    public void setValue(String value) {
        int cursor = lines.cursor();
        fill(lines, value);
        lines.seekCursor(Whence.ABSOLUTE, cursor);
        listen();
    }

    private static void fill(Lines lines, String value) {
        lines.setValueListener(text -> {});
        lines.setCursorListener(() -> {});
        lines.setSelecting(false);
        lines.setValue(value, true);
    }

    /** Breaks the lines again if necessary, cursor and selection stay. */
    public int countLines(int width) {
        if (width != lines.width) {
            Lines before = lines;
            lines = new Lines(font, width);
            lines.setCharacterLimit(maxLength);
            fill(lines, before.value());
            int cursor = before.cursor();
            lines.seekCursor(Whence.ABSOLUTE, before.selectionStart() == cursor ? before.selectionEnd() : before.selectionStart());
            lines.setSelecting(true);
            lines.seekCursor(Whence.ABSOLUTE, cursor);
            lines.setSelecting(false);
            listen();
        }
        return lines.getLineCount();
    }

    public void place(Area area) {
        setRectangle(area.w(), area.h(), area.x(), area.y());
        scroll.setContent(countLines(area.w()) * LINE);
    }

    private void cursorMoved() {
        focusedAt = Util.getMillis();
        scroll.setContent(lines.getLineCount() * LINE);
        scroll.reveal(cursorLine() * LINE, LINE);
    }

    private int cursorLine() {
        return Math.max(0, lines.getLineAtCursor());
    }

    /** Where the cursor will be when nothing moves any more. */
    public Area getCursorArea() {
        int y = Math.clamp(cursorLine() * LINE - scroll.getTarget(), 0, Math.max(0, getHeight() - LINE));
        return new Area(getX(), getY() + y, getWidth(), LINE);
    }

    public void draw(Pen pen, int color, boolean shadow) {
        var g = pen.getGraphics();
        String value = lines.value();
        int first = scroll.getOffset() / LINE;
        int last = Math.min(lines.getLineCount() - 1, (scroll.getOffset() + getHeight()) / LINE);
        for (int i = first; i <= last; i++) {
            int y = lineY(i);
            g.text(font, value.substring(lines.start(i), lines.end(i)), getX(), y, color, shadow);
            if (!lines.hasSelection() || lines.selectionStart() > lines.end(i) || lines.selectionEnd() < lines.start(i)) continue;
            int from = font.width(value.substring(lines.start(i), Math.max(lines.start(i), lines.selectionStart())));
            int to = lines.selectionEnd() > lines.end(i) ? getWidth() : font.width(value.substring(lines.start(i), lines.selectionEnd()));
            if (to > from) g.textHighlight(getX() + from, y - 1, getX() + to, y + LINE - 1, true);
        }
        if (pen.hovers(new Area(getX(), getY(), getWidth(), getHeight()))) g.requestCursor(CursorTypes.IBEAM);
        if (!isFocused()) return;
        int line = cursorLine();
        int x = getX() + font.width(value.substring(lines.start(line), Math.clamp(lines.cursor(), lines.start(line), lines.end(line))));
        int y = lineY(line);
        if (TextCursorUtils.isCursorVisible(Util.getMillis() - focusedAt)) {
            if (lines.cursor() < value.length()) TextCursorUtils.extractInsertCursor(g, x, y, color, LINE - 1);
            else TextCursorUtils.extractAppendCursor(g, font, x, y, color, shadow);
        }
        if (preedit == null) {
            Minecraft.getInstance().textInputManager().setTextInputArea(x, y, x + 1, y + LINE);
        } else {
            preedit.updateInputPosition(x, y);
            g.setPreeditOverlay(preedit);
        }
    }

    private int lineY(int line) {
        return getY() + 1 + line * LINE - scroll.getOffset();
    }

    private void moveTo(MouseButtonEvent event) {
        lines.seekCursorToPoint(event.x() - getX() + 2, (event.y() - getY() + scroll.getOffset()) / LINE * MINECRAFT_LINE);
    }

    @Override
    public void onClick(MouseButtonEvent event, boolean doubleClick) {
        lines.setSelecting(event.hasShiftDown() && !doubleClick);
        moveTo(event);
        if (!doubleClick) return;
        // Minecraft would take the word before if the cursor is in front of the first letter.
        int cursor = lines.cursor();
        if (cursor < getValue().length() && !Character.isWhitespace(getValue().charAt(cursor))) lines.seekCursor(Whence.ABSOLUTE, cursor + 1);
        lines.selectWordAtCursor();
    }

    @Override
    protected void onDrag(MouseButtonEvent event, double dx, double dy) {
        lines.setSelecting(true);
        moveTo(event);
        lines.setSelecting(event.hasShiftDown());
    }

    /** A text field is quiet. */
    @Override
    public void playDownSound(SoundManager sounds) {}

    @Override
    public boolean keyPressed(KeyEvent event) {
        return isActive() && isFocused() && lines.keyPressed(event);
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        if (!capturesInput() || !event.isAllowedChatCharacter()) return false;
        lines.insertText(event.codepointAsString());
        return true;
    }

    @Override
    public boolean capturesInput() {
        return isActive() && isFocused();
    }

    @Override
    public boolean preeditUpdated(PreeditEvent event) {
        preedit = event == null ? null : new IMEPreeditOverlay(event, font, LINE);
        return true;
    }

    @Override
    public void setFocused(boolean focused) {
        boolean before = isFocused();
        super.setFocused(focused);
        if (focused == before) return;
        focusedAt = Util.getMillis();
        Minecraft.getInstance().onTextInputFocusChange(this, focused);
        if (!focused) left.run();
    }

    @Override
    protected void extractWidgetRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {}

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        output.add(NarratedElementType.TITLE, Component.translatable("gui.narrate.editBox", getMessage(), getValue()));
    }
}
