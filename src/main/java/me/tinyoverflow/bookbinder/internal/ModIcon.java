package me.tinyoverflow.bookbinder.internal;

import com.mojang.blaze3d.platform.IconSet;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.FilterMode;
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
    /** Larger images are made smaller, the graphics card would only pick some of their pixels. */
    private static final int LARGEST = 64;
    private static final int[] COLORS = {0xff96402a, 0xff4f7a3a, 0xff3f6a8a, 0xff8a6a2f, 0xff6a4a86, 0xff2f7a72};

    private record Icon(Identifier texture, int width, int height) {}

    private static final Icon NONE = new Icon(null, 0, 0);
    /** For the chapter of the library. */
    private static final Icon BRUSH = new Icon(Identifier.withDefaultNamespace("textures/item/brush.png"), 16, 16);
    private static final Map<String, Icon> ICONS = new HashMap<>(Map.of("bookbinder", BRUSH));

    private final String modId;
    private final String name;

    public ModIcon(int size, String modId, String name) {
        super(new Area(0, 0, size, size));
        this.modId = modId;
        this.name = name;
    }

    private static final class Smooth extends DynamicTexture {
        private Smooth(String name, NativeImage image) {
            super(() -> name, image);
            sampler = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
        }
    }

    /** Null without a logo. */
    private static InputStream open(String modId) throws IOException {
        // The game has none as a mod, but its window has one.
        if (modId.equals("minecraft")) return IconSet.RELEASE.getStandardIcons(Minecraft.getInstance().getVanillaPackResources().fullResources()).get(1).get();
        var mod = FabricLoader.getInstance().getModContainer(modId).orElse(null);
        var file = mod == null ? null : mod.getMetadata().getIconPath(LARGEST).flatMap(mod::findPath).orElse(null);
        return file == null ? null : Files.newInputStream(file);
    }

    private static Icon load(String modId) {
        try (var stream = open(modId)) {
            if (stream == null) return NONE;
            NativeImage image = NativeImage.read(stream);
            int largest = Math.max(image.getWidth(), image.getHeight());
            boolean smaller = largest > LARGEST;
            if (smaller) image = shrink(image, Math.max(1, image.getWidth() * LARGEST / largest), Math.max(1, image.getHeight() * LARGEST / largest));
            var id = BookbinderClient.id("mod_icon/" + modId);
            Minecraft.getInstance().getTextureManager().register(id, smaller ? new Smooth(modId, image) : new DynamicTexture(() -> modId, image));
            return new Icon(id, image.getWidth(), image.getHeight());
        } catch (IOException | RuntimeException e) {
            BookbinderClient.LOGGER.warn("The logo of {} is not readable", modId, e);
            return NONE;
        }
    }

    /** Every new pixel is the average of the old ones it covers. */
    private static NativeImage shrink(NativeImage image, int width, int height) {
        var small = new NativeImage(width, height, false);
        for (int y = 0; y < height; y++) for (int x = 0; x < width; x++) {
            int left = x * image.getWidth() / width;
            int right = Math.max(left + 1, (x + 1) * image.getWidth() / width);
            int top = y * image.getHeight() / height;
            int bottom = Math.max(top + 1, (y + 1) * image.getHeight() / height);
            long[] sum = new long[4];
            for (int j = top; j < bottom; j++) for (int i = left; i < right; i++) {
                int color = image.getPixel(i, j);
                int alpha = color >>> 24;
                sum[3] += alpha;
                for (int k = 0; k < 3; k++) sum[k] += (long) (color >> 8 * k & 0xff) * alpha;
            }
            int result = (int) (sum[3] / ((long) (right - left) * (bottom - top))) << 24;
            for (int k = 0; k < 3 && sum[3] > 0; k++) result |= (int) (sum[k] / sum[3]) << 8 * k;
            small.setPixel(x, y, result);
        }
        image.close();
        return small;
    }

    @Override
    public void draw(Pen pen, float delta) {
        // Not computeIfAbsent, loading registers a texture and can take a moment.
        Icon icon = ICONS.get(modId);
        if (icon == null) ICONS.put(modId, icon = load(modId));
        Area area = getArea();
        int size = Math.min(area.w(), area.h());
        var g = pen.getGraphics();
        if (icon.texture != null) {
            int largest = Math.max(icon.width, icon.height);
            int w = Math.max(1, size * icon.width / largest);
            int h = Math.max(1, size * icon.height / largest);
            g.blit(RenderPipelines.GUI_TEXTURED, icon.texture, area.x() + (area.w() - w) / 2, area.y() + (area.h() - h) / 2, 0, 0, w, h, icon.width, icon.height, icon.width, icon.height);
            return;
        }
        int color = COLORS[Math.floorMod(modId.hashCode(), COLORS.length)];
        g.fill(area.x(), area.y(), area.x() + size, area.y() + size, pen.getSkin().getOutline());
        g.fill(area.x() + 1, area.y() + 1, area.x() + size - 1, area.y() + size - 1, color);
        g.fill(area.x() + 1, area.y() + 1, area.x() + size - 1, area.y() + 2, 0x4cffffff);
        String letter = name.isEmpty() ? "?" : name.substring(0, name.offsetByCodePoints(0, 1)).toUpperCase();
        int scale = Math.max(1, size / 16);
        var pose = g.pose();
        pose.pushMatrix();
        pose.translate(area.x() + size / 2f, area.y() + size / 2f);
        pose.scale(scale, scale);
        pen.text(letter, -(pen.measure(letter) - 1) / 2, -3, 0xfffff3d6);
        pose.popMatrix();
    }
}
