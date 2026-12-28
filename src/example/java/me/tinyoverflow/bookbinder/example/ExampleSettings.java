package me.tinyoverflow.bookbinder.example;

import java.util.List;
import me.tinyoverflow.bookbinder.api.BookInfo;
import me.tinyoverflow.bookbinder.api.BookPage;
import me.tinyoverflow.bookbinder.api.BookbinderMod;
import me.tinyoverflow.bookbinder.api.UpdateSource;
import me.tinyoverflow.bookbinder.api.settings.Setting;
import me.tinyoverflow.bookbinder.api.settings.SettingValue;
import me.tinyoverflow.bookbinder.api.settings.SettingsChapter;
import me.tinyoverflow.bookbinder.api.settings.SettingsFile;
import me.tinyoverflow.bookbinder.api.widget.BookEntity;
import me.tinyoverflow.bookbinder.api.widget.Column;
import me.tinyoverflow.bookbinder.api.widget.EntityView;
import me.tinyoverflow.bookbinder.api.widget.ModelMotion;
import me.tinyoverflow.bookbinder.api.widget.NumberRange;
import me.tinyoverflow.bookbinder.api.widget.Paragraph;
import me.tinyoverflow.bookbinder.api.widget.Picture;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityTypes;

/** The chapter of this mod in the book with all settings, named in {@code fabric.mod.json}. The values are in {@code config/bookbinder-example.json}. */
public final class ExampleSettings implements BookbinderMod {
    public enum Mode { BEST, ALL }

    private static final SettingsFile FILE = SettingsFile.of("bookbinder-example");
    public static final SettingValue<Boolean> THROUGH_WALLS = FILE.toggle("throughWalls", true);
    public static final SettingValue<Mode> MODE = FILE.choice("mode", Mode.BEST);
    public static final SettingValue<Integer> DISTANCE = FILE.number("distance", 64);
    public static final SettingValue<Integer> AMOUNT = FILE.number("amount", 1000);
    public static final SettingValue<Integer> COLOR = FILE.number("color", 0xd9883d);
    public static final SettingValue<String> NAME = FILE.text("name", "");
    public int deleted;

    @Override
    public SettingsChapter createSettings() {
        var chapter = new SettingsChapter();
        chapter.addCategory("marking", Component.literal("Marking")).setDescription(Component.literal("How chests are shown in the world.")).add(
            Setting.toggle(Component.literal("Through walls"), THROUGH_WALLS)
                .setDescription(Component.literal("Shows the outline of a chest even if something is in front of it.")),
            // The note shows the picture and the text of the value below the mouse.
            Setting.choice(Component.literal("Sorting"), List.of(Mode.values()), mode -> Component.literal(mode == Mode.BEST ? "best chest" : "all chests"), MODE)
                .setDescription(mode -> Component.literal(mode == Mode.BEST ? "Shows the chest your item belongs into." : "Shows all chests with your item. Blue has the most, red has little."))
                .setPicture(mode -> new Picture(Identifier.withDefaultNamespace("textures/painting/" + (mode == Mode.BEST ? "pool" : "sea") + ".png"), 32, 16)),
            Setting.slider(Component.literal("Distance"), new NumberRange(16, 128, 16), blocks -> Component.literal(blocks + " blocks"), DISTANCE)
                // Only matters for all chests, and the preview is a widget that could also move.
                .setVisible(() -> MODE.get() == Mode.ALL)
                .setPreview(shown -> new EntityView(() -> BookEntity.of(shown.get() > 64 ? EntityTypes.ENDERMAN : EntityTypes.VILLAGER)).setMotion(ModelMotion.SPIN))
                .setDescription(Component.literal("A chest can be this far away.")),
            Setting.color(Component.literal("Color"), COLOR));
        chapter.addCategory("chests", Component.literal("Chests")).setDescription(Component.literal("What is stored about them.")).add(
            Setting.text(Component.literal("Name"), NAME).setDescription(Component.literal("Shown above the list.")),
            Setting.number(Component.literal("At most"), new NumberRange(0, 5000, 100), amount -> Component.literal("" + amount), AMOUNT),
            Setting.action(Component.literal("Delete all"), Component.literal("Really delete?"), Component.literal("The chests in the world stay as they are."), Component.literal("Delete"), () -> deleted++));
        // A page of your own, if rows are not enough. This one needs a world.
        chapter.addCategory("world", Component.literal("World")).setDescription(Component.literal("Only about the world you are in."))
            .setUnavailable(() -> Minecraft.getInstance().level == null ? Component.literal("Join a world first.") : null)
            .setPage(() -> BookPage.right(Component.literal("World"), new Column(6).add(new Paragraph(() -> Component.literal("Time: " + Minecraft.getInstance().level.getGameTime())))),
                Component.literal("time"));
        return chapter;
    }

    @Override
    public UpdateSource getUpdates() {
        return UpdateSource.github("bookbinder-example/bookbinder-example").withModrinth("example").withMetadata("fabric/fabric.mod.json");
    }

    @Override
    public List<BookInfo> getBooks() {
        return List.of(BookInfo.of(NoteBook.ID, Component.literal("Notes"))
            .withTab(NoteBook.id("mobs"), Component.literal("Mobs"))
            .withTab(NoteBook.id("note"), Component.literal("One note"))
            .withTab(NoteBook.id("plain"), Component.literal("No note"))
            .withTab(NoteBook.id("figures"), Component.literal("Figures"))
            .withTab(NoteBook.id("exhibits"), Component.literal("Blocks and items")));
    }
}
