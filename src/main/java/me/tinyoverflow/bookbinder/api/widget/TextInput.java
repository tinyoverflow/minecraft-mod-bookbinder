package me.tinyoverflow.bookbinder.api.widget;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;
import me.tinyoverflow.bookbinder.api.Area;
import me.tinyoverflow.bookbinder.api.BookField;
import me.tinyoverflow.bookbinder.api.BookIcon;
import me.tinyoverflow.bookbinder.api.Pen;
import me.tinyoverflow.bookbinder.internal.FieldBox;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;

/** One line of text, with room for a symbol at the left and buttons at the right. Best as high as an {@link IconButton}, so both fit next to each other. */
public class TextInput extends Container {
    private static final int DEFAULT_LENGTH = 256;
    private static final int PADDING = 5;

    private final FieldBox box;
    private final Supplier<String> value;
    private final Consumer<String> change;
    private final List<InputButton> buttons = new ArrayList<>();
    private Supplier<Component> hint;
    private Runnable enter;
    private BookIcon icon;
    private boolean home;
    /** What {@link #value} said last. If it says something else, somebody else changed it. */
    private String last = "";
    private boolean loading;

    /** @param name for the narrator, also shown while the field is empty
     *  @param change called with every letter */
    public TextInput(Component name, Supplier<String> value, Consumer<String> change) {
        this(new Area(0, 0, 100, IconButton.SIZE), name, value, change);
        setWidth(Length.FILL);
    }

    public TextInput(Area area, Component name, Supplier<String> value, Consumer<String> change) {
        super(area);
        this.value = value;
        this.change = change;
        hint = () -> name;
        box = new FieldBox(name, DEFAULT_LENGTH);
        box.setResponder(this::typed);
        box.whenFocused(() -> {}, this::load);
        load();
    }

    private void typed(String text) {
        if (loading) return;
        change.accept(text);
        last = read();
    }

    private String read() {
        String now = value.get();
        return now == null ? "" : now;
    }

    /** Takes over a changed value right away, and not only with the next frame. */
    void load() {
        last = read();
        if (last.equals(box.getValue())) return;
        loading = true;
        box.setValue(last);
        // A long text is read from its start, and only written at its end.
        if (!box.isFocused()) box.moveCursorToStart(false);
        loading = false;
    }

    /** Shown while the field is empty. */
    public final TextInput setHint(Supplier<Component> hint) {
        this.hint = hint;
        return this;
    }

    public final TextInput setMaxLength(int maxLength) {
        // Shortening the text is not typing, so the value stays as it is until the player changes it.
        loading = true;
        // Minecraft would leave the cursor behind the end of a shorter text and crash.
        box.setValue("");
        box.setMaxLength(maxLength);
        loading = false;
        load();
        return this;
    }

    /** A symbol at the left that only says what the field is for. */
    public final TextInput setIcon(BookIcon icon) {
        this.icon = icon;
        return this;
    }

    /** From left to right at the right edge. Invisible ones keep their place, so the text does not move. */
    public final TextInput addButton(InputButton button) {
        buttons.add(button);
        return this;
    }

    /** Gets the focus when the page opens and keeps it when the player clicks elsewhere. For one field of a page. */
    public final TextInput setHome() {
        home = true;
        return this;
    }

    /** Called when the player presses Enter in the field. */
    public final TextInput setEnter(Runnable enter) {
        this.enter = enter;
        return this;
    }

    public final String getText() {
        return box.getValue();
    }

    /** As if the player had typed it. */
    public final void setText(String text) {
        box.setValue(text);
    }

    @Override
    public int getMinWidth() { return 40; }

    private int buttonsWidth() {
        return buttons.stream().mapToInt(BookWidget::getContentWidth).sum();
    }

    @Override
    public List<BookWidget> getChildren() {
        Area area = getArea();
        var visible = new ArrayList<BookWidget>();
        int x = area.x() + area.w() - buttonsWidth();
        for (InputButton button : buttons) {
            button.setArea(new Area(x, area.y(), button.getContentWidth(), area.h()));
            x += button.getContentWidth();
            if (button.isVisible()) visible.add(button);
        }
        return visible;
    }

    @Override
    public void draw(Pen pen, float delta) {
        if (!read().equals(last)) load();
        Area area = getArea();
        FieldBox.background(pen, area);
        if (icon != null) pen.icon(icon, area.x() + PADDING, area.y() + (area.h() - icon.getHeight()) / 2, pen.getSkin().getFieldHint());
        getField();
        box.draw(pen, hint.get().getString(), delta);
        super.draw(pen, delta);
    }

    @Override
    public boolean key(KeyEvent event) {
        if (enter == null || !box.isFocused() || !event.isConfirmation()) return false;
        enter.run();
        return true;
    }

    @Override
    public BookField getField() {
        Area area = getArea();
        int start = PADDING + (icon == null ? 0 : icon.getWidth() + 4);
        box.place(area.x() + start, area.y() + (area.h() - 7) / 2, Math.max(1, area.w() - start - Math.max(3, buttonsWidth())));
        int end = getChildren().stream().mapToInt(it -> it.getArea().x()).min().orElse(area.x() + area.w());
        return new BookField(box, new Area(area.x(), area.y(), end - area.x(), area.h()), () -> true, home);
    }
}
