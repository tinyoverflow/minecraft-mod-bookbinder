package me.tinyoverflow.bookbinder.api.settings;

import java.util.function.Consumer;
import java.util.function.Supplier;

/** A stored value with its default. {@link SettingsFile} creates them for you, otherwise connect your own settings. */
public final class SettingValue<T> {
    private final T defaultValue;
    private final Supplier<? extends T> getter;
    private final Consumer<? super T> setter;

    private SettingValue(T defaultValue, Supplier<? extends T> getter, Consumer<? super T> setter) {
        this.defaultValue = defaultValue;
        this.getter = getter;
        this.setter = setter;
    }

    /** @param setter also has to save it */
    public static <T> SettingValue<T> of(T defaultValue, Supplier<? extends T> getter, Consumer<? super T> setter) {
        return new SettingValue<>(defaultValue, getter, setter);
    }

    public T get() { return getter.get(); }

    public void set(T value) { setter.accept(value); }

    public T getDefault() { return defaultValue; }
}
