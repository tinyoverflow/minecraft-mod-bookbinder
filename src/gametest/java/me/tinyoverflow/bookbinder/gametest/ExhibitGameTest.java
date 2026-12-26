package me.tinyoverflow.bookbinder.gametest;

import static me.tinyoverflow.bookbinder.gametest.SkinGameTest.check;

import com.mojang.blaze3d.platform.InputConstants;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import javax.imageio.ImageIO;
import me.tinyoverflow.bookbinder.api.Area;
import me.tinyoverflow.bookbinder.api.Pen;
import me.tinyoverflow.bookbinder.api.Skins;
import me.tinyoverflow.bookbinder.api.widget.BlockView;
import me.tinyoverflow.bookbinder.api.widget.ItemView;
import me.tinyoverflow.bookbinder.api.widget.ModelView;
import me.tinyoverflow.bookbinder.example.ExhibitModel;
import me.tinyoverflow.bookbinder.example.NoteBook;
import me.tinyoverflow.bookbinder.internal.BookClock;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.slf4j.LoggerFactory;

/** Turns blocks and items, takes pictures, and tries every block and item of the game. */
public class ExhibitGameTest implements FabricClientGameTest {
    private ClientGameTestContext context;
    private Driver driver;

    @Override
    public void runTest(ClientGameTestContext context) {
        this.context = context;
        driver = new Driver(context);
        driver.window(1920, 1080, 3);
        context.runOnClient(client -> BookClock.millis = () -> 0);
        try {
            context.setScreen(() -> new Gallery(blocks(), 60, 9));
            context.waitTicks(3);
            checkFit("exhibits-without-world", context.takeScreenshot("exhibits-without-world"));
            context.runOnClient(client -> check(((Gallery) client.gui.screen()).missing().isEmpty(), "Blocks need a world"));
            try (var game = context.worldBuilder().create()) {
                driver.window(1920, 1080, 3);
                book();
                show("exhibits-blocks", () -> new Gallery(blocks(), 60, 9), 0);
                show("exhibits-items", () -> new Gallery(items(), 60, 9), 0);
                show("exhibits-all-blocks", () -> new Gallery(BuiltInRegistries.BLOCK.stream().filter(it -> !it.defaultBlockState().isAir() && !(it instanceof LiquidBlock)).map(ExhibitGameTest::view).toList(), 15, 40), 20);
                show("exhibits-all-items", () -> new Gallery(BuiltInRegistries.ITEM.stream().filter(it -> it != Items.AIR).map(it -> (ModelView) new ItemView(() -> new ItemStack(it))).toList(), 15, 40), 0);
            }
        } finally {
            BookClock.millis = Util::getMillis;
        }
    }

    private void book() {
        context.setScreen(NoteBook::new);
        driver.click(context.computeOnClient(client -> ((NoteBook) client.gui.screen()).getTabArea(((NoteBook) client.gui.screen()).getTab().id().withPath("exhibits"))));
        driver.point(-500, -500);
        context.waitTicks(3);
        context.takeScreenshot("exhibits");
        Area area = context.computeOnClient(client -> large(client.gui.screen()).getArea());
        double x = area.x() + area.w() / 2.0;
        double y = area.y() + area.h() / 2.0;
        double before = context.computeOnClient(client -> large(client.gui.screen()).getTurn());
        driver.point(x, y);
        context.getInput().holdMouse(InputConstants.MOUSE_BUTTON_LEFT);
        context.waitTick();
        driver.point(x + 20, y - 40);
        context.getInput().releaseMouse(InputConstants.MOUSE_BUTTON_LEFT);
        context.waitTicks(2);
        context.runOnClient(client -> check(Math.abs(large(client.gui.screen()).getTurn() - before - 40) < 1, "Not turned"));
        context.takeScreenshot("exhibits-from-below");
        for (int index : new int[] {1, 16, 20}) {
            context.runOnClient(client -> {
                ExhibitModel model = ((NoteBook) client.gui.screen()).exhibits;
                model.selected = model.exhibits.get(index);
            });
            context.waitTicks(3);
            context.takeScreenshot("exhibits-" + index);
        }
    }

    private static ModelView large(Screen screen) {
        return ((NoteBook) screen).getTab().right().widgets().stream().flatMap(it -> it.getChildren().stream())
            .filter(it -> it instanceof ModelView && it.isVisible()).map(it -> (ModelView) it).findFirst().orElseThrow();
    }

    /** @param most how many may have no model */
    private void show(String name, java.util.function.Supplier<Screen> gallery, int most) {
        context.setScreen(gallery::get);
        context.waitTicks(3);
        checkFit(name, context.takeScreenshot(name));
        context.runOnClient(client -> {
            var missing = ((Gallery) client.gui.screen()).missing();
            LoggerFactory.getLogger("bookbinder-gametest").info("{}: without a model are {}", name, missing);
            check(missing.size() <= most, name + ": nothing at " + missing);
        });
    }

    /** Whatever touches the edge of its area is cut off. */
    private void checkFit(String name, Path picture) {
        BufferedImage image;
        try {
            image = ImageIO.read(picture.toFile());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        var areas = context.computeOnClient(client -> ((Gallery) client.gui.screen()).views.stream().map(ModelView::getArea).toList());
        var cut = new ArrayList<Integer>();
        var empty = new ArrayList<Integer>();
        for (int i = 0; i < areas.size(); i++) {
            int left = (int) areas.get(i).x() * 3;
            int top = (int) areas.get(i).y() * 3;
            int right = left + (int) areas.get(i).w() * 3 - 1;
            int bottom = top + (int) areas.get(i).h() * 3 - 1;
            if (right >= image.getWidth() || bottom >= image.getHeight()) continue;
            int edge = 0;
            int all = 0;
            for (int x = left; x <= right; x++) for (int y = top; y <= bottom; y++) {
                if ((image.getRGB(x, y) & 0xffffff) == 0xf0e2be) continue;
                all++;
                if (x == left || y == top || x == right || y == bottom) edge++;
            }
            if (edge > 0) cut.add(i);
            if (all == 0) empty.add(i);
        }
        LoggerFactory.getLogger("bookbinder-gametest").info("{}: cut off are {}, invisible are {}", name, cut, empty);
        check(cut.isEmpty(), name + ": cut off are " + cut);
    }

    private static ModelView view(Block block) { return new BlockView(block::defaultBlockState); }

    private static List<ModelView> blocks() {
        var all = new ArrayList<ModelView>();
        all.add(new BlockView(() -> Blocks.FURNACE.defaultBlockState().setValue(BlockStateProperties.LIT, true)));
        for (Block block : List.of(Blocks.CHEST, Blocks.ENDER_CHEST, Blocks.CRAFTING_TABLE, Blocks.ANVIL, Blocks.HOPPER, Blocks.LECTERN, Blocks.ENCHANTING_TABLE, Blocks.BREWING_STAND,
            Blocks.GRASS_BLOCK, Blocks.OAK_LEAVES, Blocks.OAK_STAIRS, Blocks.OAK_FENCE, Blocks.OAK_DOOR, Blocks.OAK_SIGN, Blocks.LANTERN, Blocks.CAMPFIRE, Blocks.TORCH, Blocks.POPPY, Blocks.CACTUS,
            Blocks.BEACON, Blocks.GLASS, Blocks.ICE, Blocks.SLIME_BLOCK, Blocks.SHULKER_BOX, Blocks.DRAGON_HEAD, Blocks.PLAYER_HEAD, Blocks.CONDUIT, Blocks.BELL, Blocks.DECORATED_POT, Blocks.REDSTONE_WIRE,
            Blocks.STONE_SLAB, Blocks.LEVER, Blocks.REPEATER, Blocks.OBSERVER, Blocks.JUKEBOX)) all.add(view(block));
        return all;
    }

    private static List<ModelView> items() {
        var enchanted = new ItemStack(Items.DIAMOND_CHESTPLATE);
        enchanted.set(net.minecraft.core.component.DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        var all = new ArrayList<ModelView>();
        all.add(new ItemView(() -> enchanted));
        for (var item : List.of(Items.DIAMOND_SWORD, Items.NETHERITE_PICKAXE, Items.BOW, Items.CROSSBOW, Items.TRIDENT, Items.SHIELD, Items.MACE, Items.SPYGLASS, Items.COMPASS, Items.CLOCK, Items.ENCHANTED_BOOK, Items.APPLE,
            Items.POTION, Items.LEATHER_BOOTS, Items.FURNACE, Items.CHEST, Items.OAK_DOOR, Items.TORCH, Items.OAK_SIGN, Items.LANTERN, Items.SHULKER_BOX, Items.PLAYER_HEAD, Items.OAK_STAIRS, Items.HOPPER, Items.GRASS_BLOCK)) all.add(new ItemView(() -> new ItemStack(item)));
        return all;
    }

    private static final class Gallery extends Screen {
        private final List<ModelView> views;

        private Gallery(List<ModelView> views, int size, int columns) {
            super(Component.literal("Gallery"));
            this.views = views;
            for (int i = 0; i < views.size(); i++) views.get(i).setArea(new Area(6 + i % columns * (size + 1), 4 + i / columns * (size + 1), size, size));
        }

        private List<Integer> missing() {
            var missing = new ArrayList<Integer>();
            for (int i = 0; i < views.size(); i++) if (!views.get(i).isShown()) missing.add(i);
            return missing;
        }

        @Override
        public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
            g.fill(0, 0, width, height, 0xfff0e2be);
            var pen = new Pen(g, font, Skins.active(), mouseX, mouseY);
            for (ModelView view : views) view.draw(pen, delta);
        }
    }
}
