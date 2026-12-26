package me.tinyoverflow.bookbinder.api.settings;

/**
 * What a sheet of the note is about: a mod in the table of contents, otherwise a category or one of its settings.
 *
 * @param pages where it belongs to, a sheet still moves away when others are already open
 */
record Sheet(Pages pages, ModEntry mod, SettingsCategory category, Setting<?> setting) {}
