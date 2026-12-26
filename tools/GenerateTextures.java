import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.function.DoubleSupplier;
import javax.imageio.ImageIO;

/**
 * Draws all book textures. Run it in the project folder: java tools/GenerateTextures.java
 * The same input gives the same images, so change colors here and not in the PNG files.
 */
public class GenerateTextures {
    static final Path GUI = Path.of("src/main/resources/assets/bookbinder/textures/gui");
    static final int W = 396, H = 220;
    static final int SHINE = 0x30FFFFFF;
    /** The number of patterns is also in PaperSkin. */
    static final int CRUMPLES = 6, CRUMPLE_SIZE = 256;

    record Theme(int outline, int leather, int leatherLight, int leatherDark, int brass, int brassLight, int brassDark,
                 int pageEdge, int pageMiddle, int page, int shade, int grain, double grainAlpha,
                 int selection, int selectionBorder, int button, int buttonBorder, int buttonHoveredBorder, int primary, int primaryBorder,
                 int slot, int slotDark, int slotLight, int tab, int tabActive) {}

    static final Map<String, Theme> THEMES = Map.of(
        "light", new Theme(0x2a160c, 0x6d3f22, 0x8a5430, 0x4e2b16, 0xd9a441, 0xf5d483, 0x94691f,
            0xb99f6e, 0xd8c294, 0xf3e6c4, 0x6e4b23, 0x96733c, .13,
            0xe2cb95, 0xa87f42, 0xe2cb95, 0xa87f42, 0x94691f, 0xa5452a, 0x6b2c17,
            0xdcc798, 0xa88c58, 0xfff6dc, 0x8a6a3a, 0xb5472f),
        "dark", new Theme(0x0c0806, 0x3b2519, 0x543626, 0x23150d, 0xa07a35, 0xc9a25a, 0x5e4519,
            0x15110f, 0x1d1815, 0x2c2521, 0x000000, 0xffe1b4, .035,
            0x44382f, 0xa98250, 0x40352d, 0x17110e, 0x17110e, 0x96402a, 0x4d1d10,
            0x211b18, 0x120e0c, 0x4a3e36, 0x4c3a28, 0x96402a));

    public static void main(String[] args) throws IOException {
        save(Path.of("src/main/resources/assets/bookbinder/icon.png"), icon(THEMES.get("light")));
        for (var entry : THEMES.entrySet()) {
            String name = entry.getKey();
            Theme t = entry.getValue();
            save(GUI.resolve("book/" + name + ".png"), book(t));

            Path dir = GUI.resolve("sprites/book/" + name);
            save(dir.resolve("tab.png"), tab(t, t.tab));
            save(dir.resolve("tab_active.png"), tab(t, t.tabActive));
            save(dir.resolve("slot.png"), slot(t, t.slot));
            save(dir.resolve("slot_highlighted.png"), slot(t, t.brass));
            stretch(dir, "selection", box(t.selectionBorder, t.selection, 0, 8, 8), 1);
            stretch(dir, "button", box(t.buttonBorder, t.button, SHINE, 8, 17), 2);
            stretch(dir, "button_hovered", box(t.buttonHoveredBorder, mix(t.button, 0xffffff, .22), SHINE, 8, 17), 2);
            stretch(dir, "button_primary", box(t.primaryBorder, t.primary, SHINE, 8, 17), 2);
            stretch(dir, "button_primary_hovered", box(t.primaryBorder, mix(t.primary, 0xffffff, .15), SHINE, 8, 17), 2);
            stretch(dir, "field", field(t), 1);
            stretch(dir, "scroll_track", track(t), 1);
            stretch(dir, "scroll_thumb", thumb(t), 1);
            for (int i = 0; i < CRUMPLES; i++) save(GUI.resolve("note/" + name + "_" + i + ".png"), crumple(name.equals("dark"), i));
        }
    }

    /** An open book that is being sewn. 32 pixels wide, enlarged to 512. */
    static BufferedImage icon(Theme t) {
        int red = 0xb5472f, redLight = 0xd9694c, redDark = 0x7d2c1c;
        int steel = 0xc3ccd4, steelLight = 0xf4f8fb, steelDark = 0x7d8993;
        var small = draw(32, 32, g -> {
            rect(g, t.outline, 1, 10, 30, 21);
            rect(g, t.outline, 0, 11, 32, 19);
            rect(g, t.leather, 1, 11, 30, 19);
            rect(g, t.leatherLight, 1, 11, 30, 1);
            rect(g, t.leatherDark, 1, 29, 30, 1);
            for (int[] c : new int[][] {{1, 11}, {28, 11}, {1, 27}, {28, 27}}) {
                rect(g, t.brass, c[0], c[1], 3, 3);
                rect(g, t.brassLight, c[0], c[1], 3, 1);
                rect(g, t.brassDark, c[0], c[1] + 2, 3, 1);
            }
            rect(g, t.page, 3, 12, 26, 16);
            rect(g, mix(t.page, 0xffffff, .5), 3, 12, 26, 1);
            rect(g, t.pageMiddle, 3, 26, 26, 1);
            rect(g, t.pageEdge, 3, 27, 26, 1);
            rect(g, t.pageMiddle, 13, 12, 6, 15);
            rect(g, t.pageEdge, 15, 12, 2, 16);
            // Text, and room for the needle
            for (int i = 0; i < 4; i++) rect(g, t.pageEdge, 5, 15 + 3 * i, i == 3 ? 4 : 7, 1);
            for (int i = 2; i < 4; i++) rect(g, t.pageEdge, 20, 15 + 3 * i, i == 3 ? 4 : 7, 1);
            // Stitches
            for (int y = 15; y < 27; y += 4) {
                rect(g, red, 16, y, 1, 2);
                rect(g, redLight, 15, y, 1, 2);
                rect(g, redDark, 15, y + 2, 2, 1);
            }
            // The needle, from its tip to the eye
            var needle = draw(32, 32, n -> {
                dots(n, steel, 19, 14, 20, 14, 21, 13);
                dots(n, steelLight, 20, 13, 21, 12, 22, 11, 23, 10, 24, 9, 25, 8, 25, 7, 26, 6, 27, 5, 28, 4, 29, 4);
                dots(n, steelDark, 22, 12, 23, 11, 24, 10, 25, 9, 26, 8, 27, 7, 28, 6, 29, 5);
                dots(n, redLight, 26, 7, 27, 6, 28, 5);
            });
            var thread = draw(32, 32, n -> dots(n, redLight, 26, 6, 25, 5, 24, 4, 23, 3, 22, 2, 21, 2, 20, 1, 19, 1, 18, 1, 17, 1, 16, 2, 15, 2,
                14, 3, 13, 4, 13, 5, 12, 6, 12, 7, 12, 8, 13, 9, 13, 10, 14, 11, 14, 12, 15, 13, 15, 14));
            for (var layer : new BufferedImage[] {needle, thread}) {
                for (int y = 0; y < 32; y++) for (int x = 0; x < 32; x++) {
                    if (layer.getRGB(x, y) != 0) {
                        rect(g, t.outline, x - 1, y, 3, 1);
                        rect(g, t.outline, x, y - 1, 1, 3);
                    }
                }
                g.setComposite(AlphaComposite.SrcOver);
                g.drawImage(layer, 0, 0, null);
            }
            // The thread hides the needle only in front of the eye.
            dots(g, steelLight, 25, 7, 27, 5, 28, 4, 26, 7);
            dots(g, redLight, 26, 6, 27, 6);
            rect(g, redLight, 15, 15, 1, 2);
        });
        return draw(512, 512, g -> g.drawImage(small, 0, 0, 512, 512, null));
    }

    /** @param points x and y in turn */
    static void dots(Graphics2D g, int rgb, int... points) {
        for (int i = 0; i < points.length; i += 2) rect(g, rgb, points[i], points[i + 1], 1, 1);
    }

    static BufferedImage book(Theme t) {
        var image = new BufferedImage(512, 256, BufferedImage.TYPE_INT_ARGB);
        var g = image.createGraphics();
        // Leather cover with brass corners
        rect(g, t.outline, 1, 0, W - 2, H);
        rect(g, t.outline, 0, 1, W, H - 2);
        rect(g, t.leather, 1, 1, W - 2, H - 2);
        rect(g, t.leatherLight, 1, 1, W - 2, 1);
        rect(g, t.leatherDark, 1, H - 2, W - 2, 1);
        for (int[] c : new int[][] {{1, 1}, {W - 11, 1}, {1, H - 11}, {W - 11, H - 11}}) {
            rect(g, t.brass, c[0], c[1], 10, 10);
            rect(g, t.brassLight, c[0], c[1], 10, 1);
            rect(g, t.brassDark, c[0], c[1] + 9, 10, 1);
        }
        page(g, t, 6, 191, true);
        page(g, t, 198, 192, false);
        rect(g, t.leatherDark, 197, 6, 1, H - 13);
        g.dispose();
        return image;
    }

    static void page(Graphics2D g, Theme t, int x, int w, boolean left) {
        rect(g, t.pageEdge, x, 6, w, H - 11);
        rect(g, t.pageMiddle, x, 6, w, H - 13);
        rect(g, t.page, x + 1, 6, w - 2, H - 15);
        // Shadow towards the fold
        for (int i = 0; i < 10; i++) {
            blend(g, t.shade, .26 * (1 - i / 10.0), left ? x + w - 1 - i : x + i, 6, 1, H - 13);
        }
        // Paper grain with a fixed seed
        long s = left ? 7 : 19;
        for (int i = 0; i < 150; i++) {
            s = (s * 16807) % 2147483647L;
            int px = (int) (x + 3 + s % (w - 8));
            s = (s * 16807) % 2147483647L;
            blend(g, t.grain, t.grainAlpha, px, (int) (9 + s % (H - 22)), (int) (1 + s % 3), 1);
        }
    }

    static BufferedImage tab(Theme t, int color) {
        return draw(28, 28, g -> {
            rect(g, t.outline, 0, 0, 28, 28);
            rect(g, color, 1, 1, 26, 26);
            shine(g, 1, 1, 26);
        });
    }

    static BufferedImage slot(Theme t, int inner) {
        return draw(18, 18, g -> {
            rect(g, t.slotDark, 0, 0, 18, 18);
            rect(g, t.slotLight, 1, 1, 17, 17);
            rect(g, inner, 1, 1, 16, 16);
        });
    }

    static BufferedImage box(int border, int inner, int shine, int w, int h) {
        return draw(w, h, g -> {
            rect(g, border, 0, 0, w, h);
            rect(g, inner, 1, 1, w - 2, h - 2);
            if (shine != 0) shine(g, 1, 1, w - 2);
        });
    }

    static BufferedImage field(Theme t) {
        return draw(8, 8, g -> rect(g, t.selectionBorder, 0, 7, 8, 1));
    }

    static BufferedImage track(Theme t) {
        return draw(5, 8, g -> {
            rect(g, t.slot, 0, 0, 5, 8);
            rect(g, t.slotDark, 0, 0, 1, 8);
        });
    }

    static BufferedImage thumb(Theme t) {
        return draw(5, 8, g -> {
            rect(g, t.buttonBorder, 0, 0, 5, 8);
            rect(g, t.brass, 1, 0, 3, 7);
            rect(g, t.brassLight, 1, 0, 3, 1);
        });
    }

    /** Subtle facets and creases, transparent, to be laid over plain paper. Every facet belongs to its nearest point. */
    static BufferedImage crumple(boolean dark, int number) {
        long[] seed = {7331 + number * 90001L};
        DoubleSupplier random = () -> (seed[0] = seed[0] * 16807 % 2147483647) / 2147483647.0;
        // x, y, brightness, slope in x and y
        double[][] points = new double[56][];
        for (int i = 0; i < points.length; i++) {
            points[i] = new double[] {random.getAsDouble() * CRUMPLE_SIZE, random.getAsDouble() * CRUMPLE_SIZE,
                random.getAsDouble() * 2 - 1, random.getAsDouble() * 2 - 1, random.getAsDouble() * 2 - 1};
        }
        double strength = dark ? .5 : .45;
        return draw(CRUMPLE_SIZE, CRUMPLE_SIZE, g -> {
            for (int y = 0; y < CRUMPLE_SIZE; y++) for (int x = 0; x < CRUMPLE_SIZE; x++) {
                double[] nearest = null, second = null;
                double d1 = 1e9, d2 = 1e9;
                for (double[] point : points) {
                    double d = Math.hypot(x - point[0], (y - point[1]) * 1.15);
                    if (d < d1) {
                        d2 = d1;
                        second = nearest;
                        d1 = d;
                        nearest = point;
                    } else if (d < d2) {
                        d2 = d;
                        second = point;
                    }
                }
                double light = nearest[2] * .55 + (nearest[3] * (x - nearest[0]) + nearest[4] * (y - nearest[1])) / 26;
                light = Math.clamp(Math.round(light * 4) / 4.0, -1, 1) * .045;
                boolean crease = d2 - d1 < 1.1 && Math.abs(nearest[2] - second[2]) > .45;
                if (crease) light = nearest[2] > second[2] ? dark ? .045 : .3 : -.07;
                else if (dark && light > 0) light *= .7;
                light *= strength;
                if (light > 0) blend(g, 0xffffff, light, x, y, 1, 1);
                else if (light < 0) blend(g, dark ? 0x000000 : 0x603e14, -light * (dark ? 2.4 : 1.5), x, y, 1, 1);
            }
        });
    }

    interface Painter { void paint(Graphics2D g); }

    static BufferedImage draw(int w, int h, Painter painter) {
        var image = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        var g = image.createGraphics();
        painter.paint(g);
        g.dispose();
        return image;
    }

    static void rect(Graphics2D g, int rgb, int x, int y, int w, int h) {
        g.setComposite(AlphaComposite.Src);
        g.setColor(new Color(rgb));
        g.fillRect(x, y, w, h);
    }

    static void shine(Graphics2D g, int x, int y, int w) {
        blend(g, SHINE & 0xffffff, (SHINE >>> 24) / 255.0, x, y, w, 1);
    }

    static void blend(Graphics2D g, int rgb, double alpha, int x, int y, int w, int h) {
        g.setComposite(AlphaComposite.SrcOver.derive((float) alpha));
        g.setColor(new Color(rgb));
        g.fillRect(x, y, w, h);
    }

    static int mix(int a, int b, double part) {
        int out = 0;
        for (int shift = 0; shift <= 16; shift += 8) {
            int from = a >> shift & 255, to = b >> shift & 255;
            out |= (int) Math.round(from + (to - from) * part) << shift;
        }
        return out;
    }

    static void stretch(Path dir, String name, BufferedImage image, int border) throws IOException {
        save(dir.resolve(name + ".png"), image);
        Files.writeString(dir.resolve(name + ".png.mcmeta"), """
            {
              "gui": {
                "scaling": {
                  "type": "nine_slice",
                  "stretch_inner": true,
                  "width": %d,
                  "height": %d,
                  "border": %d
                }
              }
            }
            """.formatted(image.getWidth(), image.getHeight(), border));
    }

    static void save(Path file, BufferedImage image) throws IOException {
        Files.createDirectories(file.getParent());
        ImageIO.write(image, "png", file.toFile());
    }
}
