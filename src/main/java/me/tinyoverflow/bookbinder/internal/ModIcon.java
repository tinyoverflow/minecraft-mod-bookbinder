package me.tinyoverflow.bookbinder.internal;

import com.mojang.blaze3d.platform.IconSet;
import com.mojang.blaze3d.platform.NativeImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.util.HashMap;
import java.util.Map;
import me.tinyoverflow.bookbinder.api.Area;
import me.tinyoverflow.bookbinder.api.Pen;
import me.tinyoverflow.bookbinder.api.widget.BookWidget;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

/** The logo of a mod. Without one it is a colored square with the first letter. */
public final class ModIcon extends BookWidget {
    /** Some mods have their logo in several sizes. */
    private static final int WANTED = 128;
    private static final int[] COLORS = {0xff96402a, 0xff4f7a3a, 0xff3f6a8a, 0xff8a6a2f, 0xff6a4a86, 0xff2f7a72};

    /** The size is the one in the book, the texture has as many pixels as the screen has there. */
    private record Icon(Identifier texture, int width, int height) {}
    private record Key(String modId, int size) {}

    private static final Icon NONE = new Icon(null, 0, 0);
    /** For the chapter of the library. */
    private static final Icon BRUSH = new Icon(Identifier.withDefaultNamespace("textures/item/brush.png"), 16, 16);
    private static final Map<Key, Icon> ICONS = new HashMap<>();
    /** Pixels of the screen for each one of the book, when the icons were made. */
    private static float scale;

    private final String modId;
    private final String name;

    public ModIcon(int size, String modId, String name) {
        super(new Area(0, 0, size, size));
        this.modId = modId;
        this.name = name;
    }

    /** Null without a logo. */
    private static InputStream open(String modId) throws IOException {
        // The game has none as a mod, but its window has one.
        if (modId.equals("minecraft")) return IconSet.RELEASE.getStandardIcons(Minecraft.getInstance().getVanillaPackResources().fullResources()).get(1).get();
        var mod = FabricLoader.getInstance().getModContainer(modId).orElse(null);
        var file = mod == null ? null : mod.getMetadata().getIconPath(WANTED).flatMap(mod::findPath).orElse(null);
        return file == null ? null : Files.newInputStream(file);
    }

    private static Icon load(String modId, int size) {
        if (modId.equals("bookbinder")) return BRUSH;
        try (var stream = open(modId)) {
            if (stream == null) return NONE;
            try (var image = NativeImage.read(stream)) {
                int largest = Math.max(image.getWidth(), image.getHeight());
                int width = Math.max(1, size * image.getWidth() / largest);
                int height = Math.max(1, size * image.getHeight() / largest);
                var id = BookbinderClient.id("mod_icon/" + size + "/" + modId);
                var fitting = fit(image, Math.max(1, Math.round(width * scale)), Math.max(1, Math.round(height * scale)));
                Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(() -> modId, fitting));
                return new Icon(id, width, height);
            }
        } catch (IOException | RuntimeException e) {
            BookbinderClient.LOGGER.warn("The logo of {} is not readable", modId, e);
            return NONE;
        }
    }

    private static NativeImage fit(NativeImage image, int width, int height) {
        var pixels = new int[image.getWidth() * image.getHeight()];
        for (int i = 0; i < pixels.length; i++) pixels[i] = image.getPixel(i % image.getWidth(), i / image.getWidth());
        pixels = PixelScaler.scale(pixels, image.getWidth(), image.getHeight(), width, height);
        var result = new NativeImage(width, height, false);
        for (int i = 0; i < pixels.length; i++) result.setPixel(i % width, i / width, pixels[i]);
        return result;
    }

    private static void forget() {
        var textures = Minecraft.getInstance().getTextureManager();
        for (Icon icon : ICONS.values()) if (icon != NONE && icon != BRUSH) textures.release(icon.texture);
        ICONS.clear();
    }

    @Override
    public void draw(Pen pen, float delta) {
        Area area = getArea();
        int size = Math.min(area.w(), area.h());
        var g = pen.getGraphics();
        float now = g.pose().m00() * Minecraft.getInstance().getWindow().getGuiScale();
        if (now != scale) {
            forget();
            scale = now;
        }
        // Not computeIfAbsent, loading registers a texture and can take a moment.
        var key = new Key(modId, size);
        Icon icon = ICONS.get(key);
        if (icon == null) ICONS.put(key, icon = load(modId, size));
        if (icon.texture != null) {
            int w = icon == BRUSH ? size : icon.width;
            int h = icon == BRUSH ? size : icon.height;
            g.blit(RenderPipelines.GUI_TEXTURED, icon.texture, area.x() + (area.w() - w) / 2, area.y() + (area.h() - h) / 2, 0, 0, w, h, w, h, w, h);
            return;
        }
        int color = COLORS[Math.floorMod(modId.hashCode(), COLORS.length)];
        g.fill(area.x(), area.y(), area.x() + size, area.y() + size, pen.getSkin().getOutline());
        g.fill(area.x() + 1, area.y() + 1, area.x() + size - 1, area.y() + size - 1, color);
        g.fill(area.x() + 1, area.y() + 1, area.x() + size - 1, area.y() + 2, 0x4cffffff);
        String letter = name.isEmpty() ? "?" : name.substring(0, name.offsetByCodePoints(0, 1)).toUpperCase();
        int large = Math.max(1, size / 16);
        var pose = g.pose();
        pose.pushMatrix();
        pose.translate(area.x() + size / 2f, area.y() + size / 2f);
        pose.scale(large, large);
        pen.text(letter, -(pen.measure(letter) - 1) / 2, -3, 0xfffff3d6);
        pose.popMatrix();
    }
}
