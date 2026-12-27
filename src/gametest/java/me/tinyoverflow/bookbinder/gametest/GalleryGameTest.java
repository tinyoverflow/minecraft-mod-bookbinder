package me.tinyoverflow.bookbinder.gametest;

import java.util.Random;
import java.util.function.IntFunction;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import me.tinyoverflow.bookbinder.api.Design;
import me.tinyoverflow.bookbinder.example.NoteBook;
import me.tinyoverflow.bookbinder.example.StockBook;
import me.tinyoverflow.bookbinder.internal.Config;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

/**
 * Takes the pictures for the page of the library, and the backgrounds for the titles of the mods that have no code yet.
 * Only runs if GALLERY is set, see page/README.md in minecraft-mod-common.
 */
public class GalleryGameTest implements FabricClientGameTest {
    /** Height of the floor on the grass of the flat world. */
    private static final int FLOOR = -60;
    private ClientGameTestContext context;
    private TestSingleplayerContext game;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (System.getenv("GALLERY") == null) return;
        this.context = context;
        var driver = new Driver(context);
        driver.window(2560, 1440, 5);
        try (var world = context.worldBuilder().create()) {
            game = world;
            run("gamerule send_command_feedback false");
            run("gamerule advance_time false");
            run("gamerule advance_weather false");
            run("gamerule spawn_mobs false");
            run("gamemode creative @a");
            run("time set 2500");
            context.runOnClient(client -> client.gui.hud.toggle());
            Shaders.use(context);

            context.runOnClient(client -> Config.get().setDesign(Design.LIGHT));
            library();
            title("bookbinder", 0.5, -3.5, 0, -2);
            context.setScreen(StockBook::new);
            driver.point(-500, -500);
            context.waitTicks(5);
            context.takeScreenshot("book");
            for (String tab : new String[] {"figures", "exhibits"}) {
                context.setScreen(NoteBook::new);
                driver.click(context.computeOnClient(client -> {
                    var book = (NoteBook) client.gui.screen();
                    return book.getTabArea(book.getTab().id().withPath(tab));
                }));
                driver.point(-500, -500);
                context.waitTicks(20);
                context.takeScreenshot(tab);
            }
            context.setScreen(() -> null);

            workshop();
            title("workbook", 0.5, -3.5, 0, -2);
            site();
            title("buildbook", 200.5, 5, 180, -3);
        }
    }

    private void title(String name, double x, double z, int yaw, int pitch) {
        run("tp @a " + x + " " + FLOOR + " " + z + " " + yaw + " " + pitch);
        context.waitTicks(80);
        context.takeScreenshot("title-" + name);
    }

    private void run(String command) { game.getServer().runCommand(command); }

    private void set(int x, int y, int z, String block) { run("setblock " + x + " " + (FLOOR + y) + " " + z + " minecraft:" + block); }

    private void fill(int x1, int y1, int z1, int x2, int y2, int z2, String block) {
        run("fill " + x1 + " " + (FLOOR + y1) + " " + z1 + " " + x2 + " " + (FLOOR + y2) + " " + z2 + " minecraft:" + block);
    }

    private void frame(int x, int y, int z, String item) {
        run("summon minecraft:item_frame " + x + " " + (FLOOR + y) + " " + z + " {block_pos:[I;" + x + "," + (FLOOR + y) + "," + z + "],Facing:2b,Fixed:1b,Item:{id:\"minecraft:" + item + "\",count:1}}");
    }

    /** An empty room with beams, windows at the sides and lanterns. */
    private void room(String wall, String floor, String beam, String lantern) {
        run("tp @a 0.5 " + FLOOR + " -3.5 0 -2");
        context.waitTicks(20);
        run("kill @e[type=item_frame]");
        run("kill @e[type=item]");
        fill(-8, -1, -7, 8, 5, 6, wall);
        fill(-7, 0, -6, 7, 4, 5, "air");
        fill(-8, -1, -7, 8, -1, 6, floor);
        fill(-8, 5, -7, 8, 5, 6, floor);
        for (int x : new int[] {-8, 8}) for (int z : new int[] {-5, -1, 3}) {
            fill(x, 1, z, x, 2, z + 1, "glass");
            fill(x, 0, z - 2, x, 4, z - 2, beam);
        }
        for (int z : new int[] {-4, 0, 4}) fill(-7, 4, z, 7, 4, z, beam + "[axis=x]");
        for (int x : new int[] {-7, -2, 2, 7}) fill(x, 0, 5, x, 3, 5, beam);
        for (int x : new int[] {-5, 0, 5}) {
            for (int z : new int[] {-4, 4}) set(x, 3, z, lantern + "[hanging=true]");
            for (int z : new int[] {-3, 1}) set(x, 3, z, "light[level=15]");
        }
        // Shaders make a room darker, so there is more light than its lanterns give.
        for (int x : new int[] {-6, -3, 0, 3, 6}) {
            set(x, 4, 3, "light[level=15]");
            set(x, 1, 2, "light[level=12]");
        }
    }

    private void library() {
        room("dark_oak_planks", "dark_oak_planks", "stripped_dark_oak_log", "lantern");
        var random = new Random(3);
        IntFunction<String> books = share -> "chiseled_bookshelf[facing=north," + IntStream.range(0, 6)
            .mapToObj(slot -> "slot_" + slot + "_occupied=" + (random.nextInt(100) < share)).collect(Collectors.joining(",")) + "]";
        for (int x = -6; x <= 6; x++) for (int y = 0; y < 4; y++) {
            if (Math.abs(x) == 2) continue;
            set(x, y, 5, (x + y) % 3 == 0 ? books.apply(75) : "bookshelf");
        }
        // Niches with light, plants and tools of the trade
        fill(-6, 0, 6, 6, 3, 6, "dark_oak_planks");
        for (int x : new int[] {-5, 5}) {
            set(x, 2, 5, "air");
            set(x, 2, 5, "candle[candles=3,lit=true]");
        }
        for (int x : new int[] {-3, 3}) set(x, 2, 5, x < 0 ? "potted_fern" : "potted_azalea_bush");
        for (int x : new int[] {-6, 6}) set(x, 2, 5, "decorated_pot[facing=north]");
        for (int x : new int[] {-4, 4}) frame(x, 2, 4, x < 0 ? "writable_book" : "enchanted_book");
        for (int x : new int[] {-6, 5}) {
            set(x, 0, 3, "spruce_slab[type=top]");
            set(x, 1, 3, "candle[candles=2,lit=true]");
        }
        set(4, 0, 3, "enchanting_table");
        set(-4, 0, 3, "lectern[facing=north]");
        fill(-3, 0, -4, 3, 0, 1, "green_carpet");
        fill(-2, 0, -3, 2, 0, 0, "lime_carpet");
    }

    private void workshop() {
        room("stone_bricks", "spruce_planks", "stripped_spruce_log", "soul_lantern");
        String[] blocks = {"cartography_table", "crafting_table", "blast_furnace[facing=north,lit=true]", "smithing_table", "barrel[facing=north]", "furnace[facing=north,lit=true]", "loom[facing=north]", "crafting_table", "smoker[facing=north,lit=true]", "fletching_table"};
        int[] columns = {6, 5, 4, 3, 1, -1, -3, -4, -5, -6};
        String[] tools = {"compass", "diamond_pickaxe", "bucket", "iron_axe", "clock", "shears", "crossbow", "golden_sword", "brush", "spyglass"};
        for (int i = 0; i < columns.length; i++) {
            set(columns[i], 0, 5, "barrel[facing=north]");
            set(columns[i], 1, 5, blocks[i]);
            set(columns[i], 2, 5, "stripped_spruce_wood");
            set(columns[i], 3, 5, i % 3 == 1 ? "crafting_table" : "barrel[facing=north]");
            frame(columns[i], 2, 4, tools[i]);
        }
        fill(0, 0, 5, 0, 3, 5, "barrel[facing=north]");
        for (int x : new int[] {-6, 5}) set(x, 0, 3, "anvil[facing=east]");
        set(3, 0, 3, "grindstone[face=floor,facing=north]");
        set(-4, 0, 3, "stonecutter[facing=north]");
        fill(-3, 0, -4, 3, 0, 1, "blue_carpet");
        fill(-2, 0, -3, 2, 0, 0, "light_blue_carpet");
    }

    /** A house on a meadow: finished on the right, a frame with scaffolding on the left. The front looks south, where the sun is. */
    private void site() {
        run("tp @a 200.5 " + FLOOR + " 5 180 -3");
        context.waitTicks(60);
        run("time set 4500");
        int o = 200;
        // Trees far enough away to look like a forest
        var random = new Random(8);
        for (int x = -34; x <= 34; x += 4) for (int z = 0; z < 3; z++) {
            run("place feature minecraft:" + (random.nextInt(3) == 0 ? "birch" : "oak") + " " + (o + x + random.nextInt(3)) + " " + FLOOR + " " + (-22 - z * 6 - random.nextInt(3)));
        }
        String log = "stripped_oak_log";
        fill(o - 7, -1, -7, o + 7, -1, -13, "stone_bricks");
        for (int x : new int[] {-7, -2, 2, 7}) for (int z : new int[] {-7, -13}) fill(o + x, 0, z, o + x, 3, z, log);
        for (int z : new int[] {-7, -13}) fill(o - 7, 4, z, o + 7, 4, z, log + "[axis=x]");
        for (int x : new int[] {-7, 7}) fill(o + x, 4, -8, o + x, 4, -12, log + "[axis=z]");
        // Finished part with a roof
        fill(o + 3, 0, -7, o + 6, 3, -7, "mushroom_stem");
        fill(o + 3, 0, -7, o + 6, 0, -7, "stone_bricks");
        fill(o + 4, 1, -7, o + 5, 2, -7, "glass_pane[east=true,west=true]");
        fill(o + 7, 0, -8, o + 7, 3, -12, "mushroom_stem");
        fill(o + 2, 0, -13, o + 6, 3, -13, "mushroom_stem");
        for (int i = 0; i < 4; i++) fill(o + 1 - (i > 1 ? 1 : 0), 4 + i, -6 - i, o + 8, 4 + i, -6 - i, "spruce_stairs[facing=north]");
        // Walls in the works: the lower rows are done
        fill(o - 6, 0, -7, o - 3, 0, -7, "stone_bricks");
        fill(o - 6, 1, -7, o - 5, 1, -7, "mushroom_stem");
        // Scaffolding in front of the frame
        for (int x : new int[] {-6, -5, -4}) fill(o + x, 0, -6, o + x, x == -4 ? 1 : 3, -6, "scaffolding[distance=0]");
        // Materials
        set(o - 7, 0, -4, "oak_planks");
        fill(o - 6, 0, -4, o - 5, 1, -4, "bricks");
        set(o - 6, 2, -4, "bricks");
        fill(o + 5, 0, -4, o + 6, 1, -4, "oak_log[axis=z]");
        set(o + 6, 2, -4, "oak_log[axis=z]");
        fill(o + 3, 0, -4, o + 3, 1, -4, "stone_bricks");
        set(o - 3, 0, -4, "crafting_table");
        set(o - 3, 1, -4, "lantern");
        for (int i = 0; i < 90; i++) {
            int x = o - 16 + random.nextInt(33), z = -1 - random.nextInt(18);
            if (Math.abs(x - o) < 9 && z < -3 && z > -15) continue;
            set(x, 0, z, new String[] {"short_grass", "short_grass", "dandelion", "poppy", "oxeye_daisy"}[random.nextInt(5)]);
        }
        run("kill @e[type=item]");
    }
}
