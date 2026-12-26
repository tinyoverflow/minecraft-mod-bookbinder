package me.tinyoverflow.bookbinder.api.settings;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.function.BooleanSupplier;
import java.util.function.Function;
import java.util.function.IntFunction;
import java.util.function.Supplier;
import me.tinyoverflow.bookbinder.api.widget.BookWidget;
import me.tinyoverflow.bookbinder.api.widget.ChoiceRow;
import me.tinyoverflow.bookbinder.api.widget.ColorRow;
import me.tinyoverflow.bookbinder.api.widget.ConfirmButton;
import me.tinyoverflow.bookbinder.api.widget.Length;
import me.tinyoverflow.bookbinder.api.widget.NumberRange;
import me.tinyoverflow.bookbinder.api.widget.NumberRow;
import me.tinyoverflow.bookbinder.api.widget.Picture;
import me.tinyoverflow.bookbinder.api.widget.SliderRow;
import me.tinyoverflow.bookbinder.api.widget.SwitchRow;
import me.tinyoverflow.bookbinder.api.widget.TextRow;
import me.tinyoverflow.bookbinder.internal.Hsv;
import net.minecraft.network.chat.Component;

/** One line in a {@link SettingsCategory}. Its explanation, picture and default stand on the note next to the book. */
public final class Setting<T> {
    private interface Look<T> {
        Row<T> create(Setting<T> setting);
    }

    /** @param peeked the value the player is only looking at, null for none */
    record Row<T>(Setting<T> setting, BookWidget widget, Supplier<T> peeked) {
        private Row(Setting<T> setting, BookWidget widget) { this(setting, widget, () -> null); }

        /** What the note explains. */
        T shown() {
            T value = peeked.get();
            return value == null ? setting.getValue() : value;
        }
    }

    private final Component title;
    /** Null for an action. */
    private final SettingValue<T> value;
    private final Look<T> look;
    /** Null if a value cannot be written down. */
    private final Function<? super T, Component> name;
    /** All possible values, empty if there are too many. */
    private final List<T> values;
    private Function<? super T, Component> description = value -> null;
    private Function<? super T, Picture> picture;
    private Function<? super Supplier<T>, ? extends BookWidget> preview;
    private BooleanSupplier visible = () -> true;

    private Setting(Component title, SettingValue<T> value, List<T> values, Function<? super T, Component> name, Look<T> look) {
        this.title = Objects.requireNonNull(title, "title");
        this.value = value;
        this.values = List.copyOf(values);
        this.name = name;
        this.look = look;
    }

    /** On or off. */
    public static Setting<Boolean> toggle(Component title, SettingValue<Boolean> value) {
        return new Setting<>(title, value, List.of(true, false), it -> Component.translatable(it ? "bookbinder.settings.on" : "bookbinder.settings.off"),
            it -> new Row<>(it, new SwitchRow(title, value::get, value::set)));
    }

    /** One of a few values. Without a click, the note already shows the value below the mouse. */
    public static <T> Setting<T> choice(Component title, List<T> values, Function<T, Component> name, SettingValue<T> value) {
        return new Setting<>(title, value, values, name, it -> {
            var row = new ChoiceRow<>(title, values, name, value::get, value::set);
            return new Row<>(it, row, row::getPeeked);
        });
    }

    /** A number to drag, for small ranges. */
    public static Setting<Integer> slider(Component title, NumberRange range, IntFunction<Component> format, SettingValue<Integer> value) {
        return new Setting<>(title, value, List.of(), format::apply, it -> new Row<>(it, new SliderRow(title, range, format, value::get, value::set)));
    }

    /** A number to type. */
    public static Setting<Integer> number(Component title, NumberRange range, IntFunction<Component> format, SettingValue<Integer> value) {
        return new Setting<>(title, value, List.of(), format::apply, it -> new Row<>(it, new NumberRow(title, range, format, value::get, value::set)));
    }

    /** A color as {@code 0xRRGGBB}. */
    public static Setting<Integer> color(Component title, SettingValue<Integer> value) {
        return new Setting<>(title, value, List.of(), it -> Component.literal(Hsv.hex(it)), it -> new Row<>(it, new ColorRow(title, value::get, value::set)));
    }

    /** A short text. */
    public static Setting<String> text(Component title, SettingValue<String> value) {
        return new Setting<>(title, value, List.of(), it -> it.isEmpty() ? null : Component.literal(it), it -> new Row<>(it, new TextRow(title, value::get, value::set)));
    }

    /** A button for something that cannot be undone. It asks first. */
    public static Setting<Void> action(Component title, Component question, Component explanation, Component confirm, Runnable action) {
        return new Setting<Void>(title, null, List.of(), null, it -> new Row<>(it, new ConfirmButton(title, question, explanation, confirm, action).setWidth(Length.FILL))).setDescription(explanation);
    }

    public Setting<T> setDescription(Component description) {
        return setDescription(value -> description);
    }

    /** With an explanation for each value. Null for none. */
    public Setting<T> setDescription(Function<? super T, Component> description) {
        this.description = description;
        return this;
    }

    /** A picture for each value, as wide as the note. Null for none. */
    public Setting<T> setPicture(Function<? super T, Picture> picture) {
        this.picture = picture;
        return this;
    }

    /**
     * Something of your own above the explanation, for example a {@link me.tinyoverflow.bookbinder.api.widget.ModelView} or a widget that moves.
     * Unlike a picture it stays the same while the value changes.
     *
     * @param preview gets the value to show, which is the one below the mouse while the player chooses. Called whenever the note of this setting comes to the top
     */
    public Setting<T> setPreview(Function<? super Supplier<T>, ? extends BookWidget> preview) {
        this.preview = preview;
        return this;
    }

    /** Asked all the time, for example if this only matters together with a certain value of another setting. */
    public Setting<T> setVisible(BooleanSupplier visible) {
        this.visible = visible;
        return this;
    }

    Component getTitle() { return title; }

    boolean isVisible() { return visible.getAsBoolean(); }

    /** Null without one. */
    BookWidget createPreview(Supplier<T> shown) { return preview == null ? null : preview.apply(shown); }

    Row<T> createRow() { return look.create(this); }

    T getValue() { return value == null ? null : value.get(); }

    Component describe(T value) { return description.apply(value); }

    boolean hasPicture() { return picture != null; }

    Picture createPicture(T value) { return picture.apply(value); }

    /** Null if there is nothing to say. */
    Component nameDefault() {
        return value == null || value.getDefault() == null ? null : name.apply(value.getDefault());
    }

    /** What the search looks through, apart from the name of the category. */
    List<String> getSearchTexts() {
        var texts = new ArrayList<String>();
        texts.add(title.getString());
        for (T value : values.isEmpty() ? Collections.singletonList(getValue()) : values) {
            Component text = describe(value);
            if (text != null) texts.add(text.getString());
            // On and off would match nearly everywhere.
            if (!values.isEmpty() && !(value instanceof Boolean)) texts.add(name.apply(value).getString());
        }
        return texts;
    }
}
