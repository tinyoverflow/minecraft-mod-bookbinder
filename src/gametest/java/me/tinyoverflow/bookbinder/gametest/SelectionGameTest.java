package me.tinyoverflow.bookbinder.gametest;

import static me.tinyoverflow.bookbinder.gametest.SkinGameTest.check;

import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.InputConstants;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.function.Consumer;
import javax.imageio.ImageIO;
import me.tinyoverflow.bookbinder.api.selection.BlockBox;
import me.tinyoverflow.bookbinder.api.selection.Placement;
import me.tinyoverflow.bookbinder.api.selection.Selection;
import me.tinyoverflow.bookbinder.internal.selection.SelectionTool;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;

/** Marks out boxes in the world, flying and on foot. */
public class SelectionGameTest implements FabricClientGameTest {
    /** The player stands on it at 0/0. */
    private static final int FLOOR = 100;
    private static final BlockBox BOX = BlockBox.between(-3, FLOOR - 1, 6, 3, FLOOR, 9);
    private static final Vec3 EYE = new Vec3(-2.5, FLOOR + 8, -1);

    private ClientGameTestContext context;
    private Consumer<String> command;
    /** What the last selection has returned. */
    private BlockBox done;
    private boolean cancelled;

    @Override
    public void runTest(ClientGameTestContext context) {
        this.context = context;
        try (var game = context.worldBuilder().create()) {
            command = game.getServer()::runCommand;
            new Driver(context).window(1680, 944, 4);
            command.accept("forceload add -16 -16 16 16");
            command.accept("fill -12 " + (FLOOR - 1) + " -12 12 " + (FLOOR - 1) + " 12 minecraft:smooth_stone");
            command.accept("fill -12 " + FLOOR + " -12 12 " + (FLOOR + 12) + " 12 minecraft:air");
            // A wall that the camera cannot pass.
            command.accept("fill -12 " + FLOOR + " -4 12 " + (FLOOR + 12) + " -4 minecraft:glass");
            command.accept("gamemode survival @a");
            command.accept("time set noon");
            command.accept("tp @a 0.5 " + FLOOR + " 0.5 0 0");
            context.waitFor(client -> client.player.blockPosition().equals(new BlockPos(0, FLOOR, 0)));
            context.waitTicks(10);

            camera();
            corners();
            handles();
            placing();
            rules();
            packs();
            onFoot();
            interrupted();
            start(selection());
        }
        context.waitTicks(2);
        context.runOnClient(client -> check(Selection.getActive() == null && !SelectionTool.isFlying(), "Still active after leaving"));
        context.runOnClient(client -> {
            try {
                selection().start();
            } catch (IllegalStateException expected) {
                return;
            }
            throw new AssertionError("Starts without a world");
        });
    }

    private Selection selection() {
        return Selection.of(Component.literal("Test")).onDone(it -> done = it).onCancel(() -> cancelled = true);
    }

    private void start(Selection selection) {
        done = null;
        cancelled = false;
        context.runOnClient(client -> selection.start());
        context.waitTicks(3);
    }

    private void click() {
        context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
        context.waitTicks(3);
    }

    private BlockBox apply() {
        context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_RIGHT);
        context.waitTicks(3);
        context.runOnClient(client -> check(Selection.getActive() == null && client.getCameraEntity() == client.player, "The camera has not returned"));
        check(done != null && !cancelled, "Not applied");
        return done;
    }

    private void camera() {
        var selection = selection();
        context.runOnClient(client -> client.gui.setScreen(new PauseScreen(false)));
        start(selection);
        context.runOnClient(client -> {
            check(client.gui.screen() == null && client.getCameraEntity() != client.player, "The camera does not fly");
            check(Selection.getActive() == selection, "Another selection is active");
            check(Math.abs(client.gameRenderer.mainCamera().position().y - client.player.getEyeY()) < .05, "The view jumps at the start");
            check(!SelectionTool.isPlayerInView(), "The own head is seen from inside");
        });
        context.takeScreenshot("selection-start");
        context.getInput().holdKeyFor(InputConstants.KEY_SPACE, 12);
        context.getInput().holdKeyFor(InputConstants.KEY_S, 40);
        context.waitTicks(10);
        context.runOnClient(client -> {
            var eye = SelectionTool.getCamera().getEyePosition();
            check(eye.y > FLOOR + 4, "Not flown up: " + eye);
            check(eye.z > -3 && eye.z < -2, "Not stopped by the wall: " + eye);
            check(client.player.blockPosition().equals(new BlockPos(0, FLOOR, 0)), "The player has moved");
            check(SelectionTool.isPlayerInView(), "The player is not shown");
        });
        context.getInput().pressKey(InputConstants.KEY_ESCAPE);
        context.waitTicks(3);
        context.runOnClient(client -> check(cancelled && done == null && Selection.getActive() == null && client.gui.screen() == null, "Escape does not cancel"));
    }

    /** From below the ground up into the air. */
    private void corners() {
        start(selection().previous(BOX));
        aim(EYE, new Vec3(-2.5, FLOOR, 5.5));
        context.getInput().scroll(-2);
        context.waitTicks(3);
        context.takeScreenshot("selection-first");
        click();
        aim(EYE, new Vec3(3.5, FLOOR, 10.5));
        context.takeScreenshot("selection-second");
        click();
        // Half a step twice is one.
        context.getInput().scroll(.5);
        context.getInput().scroll(.5);
        context.getInput().scroll(4);
        context.waitTicks(3);
        context.takeScreenshot("selection-height");
        click();
        var box = apply();
        check(box.equals(BlockBox.between(-3, FLOOR - 3, 5, 3, FLOOR + 4, 10)), "Box " + box);
    }

    private void handles() {
        check(context.computeOnClient(client -> Selection.isInReach(BOX) && !Selection.isInReach(BlockBox.between(500, 0, 0, 501, 0, 0))), "Reach");
        start(selection().box(BOX));
        aim(new Vec3(-4.6, FLOOR + 2, 4.2), new Vec3(-3, FLOOR + 1, 6));
        context.waitTicks(12);
        context.takeScreenshot("selection-close-corner");
        aim(new Vec3(1.8, FLOOR + 2.6, 4.2), new Vec3(.5, FLOOR, 6));
        context.waitTicks(12);
        context.takeScreenshot("selection-close-side");
        aim(EYE, new Vec3(-1, FLOOR + 2, 7));
        context.waitTicks(10);
        context.takeScreenshot("selection-handles");
        hold(new Vec3(.5, FLOOR + 1, 8), "selection-wave");
        hold(new Vec3(4, FLOOR + 1, 10), "selection-edges");
        drag(EYE, new Vec3(.5, FLOOR + 1, 8), new Vec3(.5, FLOOR + 4, 8), "selection-side");
        expect(BlockBox.between(-3, FLOOR - 1, 6, 3, FLOOR + 3, 9));
        // To look up only changes the height, even if there is nothing but sky.
        drag(EYE, new Vec3(4, FLOOR + 4, 10), new Vec3(4, FLOOR + 9, 10), null);
        expect(BlockBox.between(-3, FLOOR - 1, 6, 3, FLOOR + 8, 9));
        drag(EYE, new Vec3(4, FLOOR + 9, 10), new Vec3(4, FLOOR + 4, 10), null);
        expect(BlockBox.between(-3, FLOOR - 1, 6, 3, FLOOR + 3, 9));
        // From above it goes along the ground.
        drag(new Vec3(4, FLOOR + 16, 9), new Vec3(4, FLOOR + 4, 10), new Vec3(6, FLOOR + 4, 12), null);
        expect(BlockBox.between(-3, FLOOR - 1, 6, 5, FLOOR + 3, 11));
        // Further than the other side: one block is left.
        drag(EYE, new Vec3(1.5, FLOOR + 4, 9), new Vec3(1.5, FLOOR - 1, 9), null);
        expect(BlockBox.between(-3, FLOOR - 1, 6, 5, FLOOR - 1, 11));
        aim(EYE, new Vec3(6, FLOOR, 12));
        context.getInput().scroll(2);
        context.waitTicks(3);
        check(apply().equals(BlockBox.between(-3, FLOOR - 1, 6, 5, FLOOR + 1, 11)), "Box " + done);
    }

    /** Something with a fixed size: moved, turned and cut. */
    private void placing() {
        var changes = new ArrayList<Placement>();
        var placed = new ArrayList<Placement>();
        // Its middle is at .5, FLOOR + 2, 8.5.
        var all = BlockBox.between(-3, FLOOR, 7, 3, FLOOR + 3, 9);
        start(selection().placing(Placement.of(all)).onChange(changes::add).onPlaced(placed::add));
        check(changes.equals(List.of(Placement.of(all))), "Not told about the start: " + changes);
        aim(EYE, new Vec3(-2.5, FLOOR + 6, 8));
        context.waitTicks(10);
        context.takeScreenshot("placing-rest");
        var middle = new Vec3(.5, FLOOR + 2, 8.5);
        aim(EYE, middle);
        context.waitTicks(12);
        context.takeScreenshot("placing-middle");
        // Away from the player, at the same height. They look a bit to the side, so it goes there too.
        context.getInput().scroll(2);
        context.waitTicks(10);
        expect(new BlockBox(-2, FLOOR, 9, 4, FLOOR + 3, 11));
        context.getInput().scroll(-2);
        context.waitTicks(10);
        // The arrow to the west only moves it along its axis.
        aim(EYE, middle.add(-1, 0, 0));
        context.waitTicks(10);
        context.takeScreenshot("placing-arrow");
        drag(EYE, middle.add(-1, 0, 0), middle.add(-4, 1, 0), null);
        expect(new BlockBox(-6, FLOOR, 7, 0, FLOOR + 3, 9));
        context.waitTicks(10);
        // Pulled at a side, but never further than it was.
        var up = EYE.add(-3, 0, 0);
        drag(up, new Vec3(-2.5, FLOOR + 4, 8.5), new Vec3(-2.5, FLOOR + 2, 8.5), "placing-cut");
        expect(new BlockBox(-6, FLOOR, 7, 0, FLOOR + 1, 9));
        drag(up, new Vec3(1, FLOOR + 1, 8.5), new Vec3(5, FLOOR + 1, 8.5), null);
        expect(new BlockBox(-6, FLOOR, 7, 0, FLOOR + 1, 9));
        // A click on the ring turns it, four of them end where they began.
        for (int i = 1; i <= 4; i++) {
            var box = context.computeOnClient(client -> SelectionTool.getBox());
            var ring = new Vec3((box.minX() + box.maxX() + 1) / 2.0, (box.minY() + box.maxY() + 1) / 2.0, (box.minZ() + box.maxZ() + 1) / 2.0);
            double size = 1.25 * Math.max(1, Math.sqrt(ring.distanceTo(up) / 10));
            aim(up, ring.add(0, 0, -22 / 16.0 * size));
            context.waitTicks(12);
            if (i == 1) context.takeScreenshot("placing-ring");
            click();
            context.waitTicks(1);
            if (i == 1) context.takeScreenshot("placing-turning");
            context.waitTicks(12);
            int turns = i % 4;
            context.runOnClient(client -> check(SelectionTool.getPlacement().turns() == turns, "Turns: " + SelectionTool.getPlacement()));
        }
        expect(new BlockBox(-6, FLOOR, 7, 0, FLOOR + 1, 9));
        // Pulled along, the ring stays below the mouse, but the box only turns in quarters.
        turnRing(up, 35, 0, "placing-ring-35");
        turnRing(up, 65, 1, "placing-ring-65");
        turnRing(up, -65, 0, "placing-ring-back");
        expect(new BlockBox(-6, FLOOR, 7, 0, FLOOR + 1, 9));
        apply();
        var last = new Placement(new BlockBox(-6, FLOOR, 7, 0, FLOOR + 1, 9), new BlockBox(-6, FLOOR, 7, 0, FLOOR + 3, 9), 0);
        check(placed.equals(List.of(last)) && changes.getLast().equals(last) && done.equals(last.box()), "Placed " + placed);
    }

    /** @param degrees clockwise from above */
    private void turnRing(Vec3 eye, double degrees, int turns, String screenshot) {
        var box = context.computeOnClient(client -> SelectionTool.getBox());
        var middle = new Vec3((box.minX() + box.maxX() + 1) / 2.0, (box.minY() + box.maxY() + 1) / 2.0, (box.minZ() + box.maxZ() + 1) / 2.0);
        double size = 22 / 16.0 * 1.25 * Math.max(1, Math.sqrt(middle.distanceTo(eye) / 10));
        double angle = Math.toRadians(degrees);
        drag(eye, middle.add(0, 0, -size), middle.add(Math.sin(angle) * size, 0, -Math.cos(angle) * size), screenshot);
        context.waitTicks(12);
        context.runOnClient(client -> check(SelectionTool.getPlacement().turns() == turns, "Turns after " + degrees + "°: " + SelectionTool.getPlacement()));
    }

    private void hold(Vec3 handle, String screenshot) {
        aim(EYE, handle);
        context.getInput().holdMouse(InputConstants.MOUSE_BUTTON_LEFT);
        context.waitTicks(3);
        context.takeScreenshot(screenshot);
        context.waitTicks(20);
        context.takeScreenshot(screenshot + "-held");
        context.getInput().releaseMouse(InputConstants.MOUSE_BUTTON_LEFT);
        context.waitTicks(10);
    }

    /** A box that is not allowed cannot be pulled, and the selection ends when nobody wants it. */
    private void rules() {
        var wanted = new boolean[] {true};
        start(selection().box(BOX).allow(it -> it.height() <= 3).whileTrue(() -> wanted[0]));
        drag(EYE, new Vec3(.5, FLOOR + 1, 8), new Vec3(.5, FLOOR + 6, 8), "selection-large");
        context.runOnClient(client -> check(SelectionTool.getBox().height() <= 3, "Too large: " + SelectionTool.getBox()));
        wanted[0] = false;
        context.waitTicks(2);
        context.runOnClient(client -> check(Selection.getActive() == null && done == null && !cancelled, "Does not end"));
    }

    /** A resource pack replaces the handles, and one above it with a broken file does not get in the way. */
    private void packs() {
        var folder = context.computeOnClient(client -> client.getResourcePackDirectory());
        var before = context.computeOnClient(client -> List.copyOf(client.getResourcePackRepository().getSelectedIds()));
        try (var original = SelectionGameTest.class.getResourceAsStream("/assets/bookbinder/blockbench/side.bbmodel")) {
            var project = JsonParser.parseReader(new InputStreamReader(original)).getAsJsonObject();
            var image = new BufferedImage(32, 32, BufferedImage.TYPE_INT_RGB);
            for (int i = 0; i < 32 * 32; i++) image.setRGB(i % 32, i / 32, 0xff00ff);
            var png = new ByteArrayOutputStream();
            ImageIO.write(image, "png", png);
            project.getAsJsonArray("textures").get(0).getAsJsonObject().addProperty("source", "data:image/png;base64," + Base64.getEncoder().encodeToString(png.toByteArray()));
            writePack(folder.resolve("handles-pink"), project.toString());
            writePack(folder.resolve("handles-broken"), "{}");
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        var with = new ArrayList<>(before);
        with.addAll(List.of("file/handles-pink", "file/handles-broken"));
        select(with);
        start(selection().box(BOX));
        aim(EYE, new Vec3(-1, FLOOR + 2, 7));
        context.waitTicks(10);
        context.takeScreenshot("selection-pack");
        apply();
        select(before);
    }

    private static void writePack(Path folder, String side) throws IOException {
        var models = Files.createDirectories(folder.resolve("assets/bookbinder/blockbench"));
        Files.writeString(models.resolve("side.bbmodel"), side);
        Files.writeString(folder.resolve("pack.mcmeta"), "{\"pack\": {\"description\": \"Test\", \"min_format\": 65, \"max_format\": 9999}}");
    }

    private void select(List<String> packs) {
        var reload = context.computeOnClient(client -> {
            var repository = client.getResourcePackRepository();
            repository.reload();
            repository.setSelected(packs);
            check(repository.getSelectedIds().containsAll(packs), "Missing packs: " + packs + ", there are " + repository.getAvailableIds());
            return client.reloadResourcePacks();
        });
        context.waitFor(client -> reload.isDone() && client.gui.overlay() == null, 1200);
        context.waitTicks(20);
    }

    private void onFoot() {
        start(selection().flying(false));
        int slot = context.computeOnClient(client -> client.player.getInventory().getSelectedSlot());
        context.runOnClient(client -> check(Selection.getActive() != null && !SelectionTool.isFlying() && client.getCameraEntity() == client.player, "Not on foot"));
        context.getInput().scroll(-1);
        context.waitTicks(2);
        context.runOnClient(client -> check(client.player.getInventory().getSelectedSlot() == slot, "The mouse wheel chooses another slot"));
        context.runOnClient(client -> Selection.stop());
        check(done == null && !cancelled, "Something was called");
    }

    private void interrupted() {
        start(selection());
        context.waitTicks(7);
        command.accept("damage @p 1");
        context.waitTicks(5);
        context.runOnClient(client -> check(Selection.getActive() == null && client.getCameraEntity() == client.player && client.gui.screen() == null, "Damage does not stop the camera"));
        // Golden hearts protect the health, but not the camera.
        command.accept("effect give @p minecraft:absorption 60 1");
        context.waitTicks(20);
        start(selection());
        command.accept("damage @p 1");
        context.waitTicks(5);
        context.runOnClient(client -> check(Selection.getActive() == null, "Damage does not stop the camera with golden hearts"));
        check(done == null && !cancelled, "Something was called");
    }

    private void expect(BlockBox expected) {
        context.runOnClient(client -> check(SelectionTool.getBox().equals(expected), "Box " + SelectionTool.getBox() + " instead of " + expected));
    }

    private void drag(Vec3 eye, Vec3 from, Vec3 to, String screenshot) {
        aim(eye, from);
        context.getInput().holdMouse(InputConstants.MOUSE_BUTTON_LEFT);
        context.waitTicks(3);
        aim(eye, to);
        context.waitTicks(8);
        if (screenshot != null) context.takeScreenshot(screenshot);
        context.getInput().releaseMouse(InputConstants.MOUSE_BUTTON_LEFT);
        context.waitTicks(3);
    }

    private void aim(Vec3 eye, Vec3 to) {
        context.runOnClient(client -> {
            var camera = client.getCameraEntity();
            camera.setPos(eye.subtract(0, camera.getEyeHeight(), 0));
            var way = to.subtract(eye);
            camera.setYRot((float) Math.toDegrees(Math.atan2(-way.x, way.z)));
            camera.setXRot((float) -Math.toDegrees(Math.atan2(way.y, way.horizontalDistance())));
            camera.setOldPosAndRot();
        });
        context.waitTicks(3);
    }
}
