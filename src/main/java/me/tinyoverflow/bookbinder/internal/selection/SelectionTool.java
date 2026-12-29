package me.tinyoverflow.bookbinder.internal.selection;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import me.tinyoverflow.bookbinder.api.Skins;
import me.tinyoverflow.bookbinder.api.TextLayout;
import me.tinyoverflow.bookbinder.api.selection.BlockBox;
import me.tinyoverflow.bookbinder.api.selection.Placement;
import me.tinyoverflow.bookbinder.api.selection.Selection;
import me.tinyoverflow.bookbinder.internal.BookbinderClient;
import me.tinyoverflow.bookbinder.internal.mixin.CameraAccessor;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Runs a {@link Selection}: two corners on the ground, then the height, and at the end the player can pull at each corner and side.
 * Something with a fixed size can also be moved and turned. The mouse wheel moves everything block by block.
 */
public final class SelectionTool {
    private enum Step { FIRST, SECOND, HEIGHT, ADJUST }

    /** Blocks that the camera can be away from the player, and that it can see. */
    public static final int RANGE = 128;
    /** How far away the corner is if there is nothing in sight. */
    private static final int AHEAD = 8;
    /** A hand on the mouse is never completely still. */
    private static final double SAME = .02;
    /** For a box that can be as large as the player wants. */
    private static final BlockBox EVERYWHERE = new BlockBox(Integer.MIN_VALUE / 4, Integer.MIN_VALUE / 4, Integer.MIN_VALUE / 4, Integer.MAX_VALUE / 4, Integer.MAX_VALUE / 4, Integer.MAX_VALUE / 4);
    private static final Vec3 UP = new Vec3(0, 1, 0);
    private static final int WIDTH = 150;
    /** Bright enough to stand out from grass, also with shaders. */
    static final int GREEN = 0x7dffa8;

    /** Null if there is none. */
    private static Selection selection;
    private static ClientLevel level;
    /** Null on foot. */
    private static FreeCamera camera;
    private static CameraType before;
    private static Step step;
    private static BlockPos first;
    /** What a click would choose, null while there is nothing to choose. */
    private static BlockPos target;
    /** The block below or above it that the player looks at. */
    private static BlockPos aim;
    /** Blocks between the two, negative if the corner is below. */
    private static int raised;
    /** Some mice and touchpads scroll less than a whole step at once. */
    private static double scrolled;
    /** Null until there is a corner. */
    private static BlockBox box;
    /** How far the box can go. */
    private static BlockBox limit;
    private static int turns;
    /** What {@link #turned} is about, and how it was before. Otherwise it would end up somewhere else after four turns. */
    private static Placement unturned;
    private static Placement turned;
    private static int turnedBy;
    /** Follows the box smoothly. */
    private static AABB shown;
    private static Fittings fittings;
    private static Handle hovered;
    /** Where the player looked when the wheel moved a handle away. It stays theirs until they look somewhere else. */
    private static Vec3 scrolledAt;
    /** Where they look now. */
    private static Sight view;
    /** What was left of a block when the wheel moved the middle. */
    private static Vec3 rest = Vec3.ZERO;
    /** What the player pulls at, and the box and the place where they began. */
    private static Handle held;
    private static Placement heldStart;
    /** If they do not pull at the ring, a click is one turn. */
    private static boolean heldStill;
    private static Vec3 heldAt;
    /** Where they looked at that moment. The height uses the first one too. */
    private static double heldAlong;
    private static Vec3 heldPlace;
    private static double heldDistance;
    /** Whether they looked almost straight down at a corner, or straight at a side. */
    private static boolean heldAhead;
    private static long lastFrame;
    private static float health;
    private static int hurtTime;
    private static boolean tooLarge;

    private SelectionTool() {}

    public static void register() {
        LevelRenderEvents.COLLECT_SUBMITS.register(Shapes::submit);
        ClientTickEvents.END_CLIENT_TICK.register(SelectionTool::tick);
        HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT, BookbinderClient.id("selection"), (g, delta) -> drawHint(g));
    }

    public static boolean isActive() { return selection != null; }
    /** Null if there is none. */
    public static Selection getSelection() { return selection; }
    /** Whether the player stays behind while the camera flies. */
    public static boolean isFlying() { return camera != null; }
    public static Entity getCamera() { return camera; }
    /** What is marked so far, null if there is nothing yet. */
    public static BlockBox getBox() { return box; }
    /** How far the box can go and how often it is turned, null if it is not something with a fixed size. */
    public static Placement getPlacement() { return selection == null || selection.getPlacement() == null ? null : current(); }
    private static Placement current() { return new Placement(box, limit, turns); }
    /** False while the camera is still inside of the player, or almost. */
    public static boolean isPlayerInView() {
        var player = Minecraft.getInstance().player;
        return camera != null && player != null && !player.getBoundingBox().inflate(.4).contains(camera.getEyePosition());
    }

    public static boolean isInReach(BlockBox box) {
        var player = Minecraft.getInstance().player;
        return player != null && boundsOf(box).distanceToSqr(player.getEyePosition()) < RANGE * RANGE;
    }

    public static void start(Selection chosen) {
        Minecraft client = Minecraft.getInstance();
        if (client.player == null || client.level == null) throw new IllegalStateException("There is no world to select something in");
        stop();
        selection = chosen;
        level = client.level;
        var place = chosen.getPlacement();
        box = place != null ? place.box() : chosen.getBox();
        limit = place != null ? place.limit() : EVERYWHERE;
        turns = place != null ? place.turns() : 0;
        turned = null;
        step = box == null ? Step.FIRST : Step.ADJUST;
        first = target = aim = null;
        raised = 0;
        scrolled = 0;
        shown = null;
        fittings = new Fittings(turns);
        scrolledAt = null;
        hovered = held = null;
        tooLarge = false;
        health = client.player.getHealth();
        hurtTime = client.player.hurtTime;
        client.gui.setScreen(null);
        if (place != null) chosen.getOnChange().accept(place);
        if (!chosen.isFlying()) return;
        before = client.options.getCameraType();
        client.options.setCameraType(CameraType.FIRST_PERSON);
        camera = new FreeCamera(client.player);
        see(client, camera);
    }

    /** At once, otherwise the view would sink or rise for a moment. */
    private static void see(Minecraft client, Entity entity) {
        client.setCameraEntity(entity);
        var view = (CameraAccessor) client.gameRenderer.mainCamera();
        view.setEyeHeight(entity.getEyeHeight());
        view.setEyeHeightOld(entity.getEyeHeight());
    }

    public static void stop() {
        selection = null;
        level = null;
        box = null;
        if (camera == null) return;
        Minecraft client = Minecraft.getInstance();
        if (client.getCameraEntity() == camera && client.player != null) see(client, client.player);
        client.options.setCameraType(before);
        camera = null;
    }

    public static void cancel() {
        Selection chosen = selection;
        stop();
        chosen.getOnCancel().run();
    }

    private static void finish() {
        Selection chosen = selection;
        Placement last = current();
        stop();
        chosen.getOnDone().accept(last.box());
        if (chosen.getPlacement() != null) chosen.getOnPlaced().accept(last);
    }

    /** Before anything else in a tick can move the camera away. */
    private static void tick(Minecraft client) {
        if (selection == null) return;
        boolean hurt = client.player == null || client.player.getHealth() < health || client.player.hurtTime > hurtTime || client.player.isDeadOrDying();
        boolean gone = !selection.isWanted();
        // Something else can take the camera too, for example the server.
        if (hurt || gone || client.level != level || camera != null && client.getCameraEntity() != camera) {
            stop();
            return;
        }
        health = client.player.getHealth();
        hurtTime = client.player.hurtTime;
        if (camera != null && client.gui.screen() == null) camera.fly(client.options);
        else if (camera != null) camera.setOldPosAndRot();
    }

    /** Before each frame, so that everything follows the mouse smoothly. */
    public static void frame(float partial) {
        Shapes.clear();
        Minecraft client = Minecraft.getInstance();
        if (selection == null || client.player == null || client.level != level) return;
        long now = System.nanoTime();
        double seconds = Math.min((now - lastFrame) / 1e9, .1);
        lastFrame = now;
        Entity from = client.getCameraEntity();
        var sight = new Sight(from.getEyePosition(partial), from.getViewVector(partial));
        if (client.gui.screen() == null) {
            switch (step) {
                case FIRST -> {
                    aim = look(client, sight);
                    if (aim == null) aim = ahead(sight);
                    raise(0);
                }
                case SECOND -> {
                    aim = look(client, sight);
                    if (aim == null) {
                        // In the air at the same height as the first corner.
                        Vec3 level = sight.at(first.getY() + .5, RANGE);
                        aim = level == null ? ahead(sight) : BlockPos.containing(level.x, first.getY(), level.z);
                    }
                    target = aim;
                    box = between(first, aim.atY(first.getY()));
                    tooLarge = isTooLarge(box);
                }
                case HEIGHT -> {
                    double along = sight.along(Vec3.atCenterOf(aim), UP);
                    if (Double.isNaN(heldAlong)) heldAlong = along;
                    if (!Double.isNaN(along)) target = aim.above((int) Math.round(along - heldAlong));
                    target = target.atY(Math.clamp(target.getY(), level.getMinY(), level.getMaxY()));
                    raise(0);
                    tooLarge = isTooLarge(box);
                }
                case ADJUST -> pull(client, sight);
            }
        }
        draw(sight, seconds);
    }

    private static BlockPos ahead(Sight sight) { return BlockPos.containing(sight.eye().add(sight.direction().scale(AHEAD))); }

    /** Null if nothing is in sight. */
    private static BlockPos look(Minecraft client, Sight sight) {
        var hit = level.clip(new ClipContext(sight.eye(), sight.eye().add(sight.direction().scale(RANGE)), ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, client.player));
        return hit.getType() == HitResult.Type.MISS ? null : hit.getBlockPos();
    }

    private static boolean sees(Vec3 eye, Vec3 place) {
        return level.clip(new ClipContext(eye, place, ClipContext.Block.VISUAL, ClipContext.Fluid.ANY, Minecraft.getInstance().player)).getType() == HitResult.Type.MISS;
    }

    /** One block for each step of the mouse wheel. */
    public static void scroll(double amount) {
        scrolled += amount;
        int steps = (int) scrolled;
        scrolled -= steps;
        if (steps == 0) return;
        if (step == Step.FIRST || step == Step.HEIGHT) raise(steps);
        if (step != Step.ADJUST || hovered == null) return;
        scrolledAt = view.direction();
        if (hovered.kind() == Handle.Kind.TURN) {
            heldStill = false;
            turn(steps);
            if (held != null) heldStart = current();
            return;
        }
        if (hovered.equals(Handle.MIDDLE)) {
            push(steps);
            return;
        }
        BlockBox before = box;
        change(hovered.step(current(), steps));
        if (held != null && !box.equals(before)) heldStart = hovered.step(heldStart, steps);
    }

    /** Everything goes away from the player, or comes closer. It never gets behind them. */
    private static void push(int steps) {
        Vec3 away = view.away();
        double distance = boundsOf(box).getCenter().subtract(view.eye()).dot(away) / away.length();
        if (steps < 0) steps = -Math.min(-steps, (int) Math.max(0, (distance - 1) / away.length()));
        if (steps == 0) return;
        Vec3 way = away.scale(steps).add(rest);
        int x = (int) Math.round(way.x);
        int y = (int) Math.round(way.y);
        int z = (int) Math.round(way.z);
        rest = way.subtract(x, y, z);
        change(current().moved(x, y, z));
        // From now on it follows them at the new distance.
        if (held != null) grab(view);
    }

    /** Moves what the player would choose now up or down, but never out of the world. */
    private static void raise(int steps) {
        BlockPos base = step == Step.HEIGHT ? target : aim;
        if (base == null) return;
        if (step == Step.HEIGHT) {
            int y = Math.clamp(base.getY() + raised + steps, level.getMinY(), level.getMaxY());
            if (steps != 0) raised = y - base.getY();
            box = between(first, base.atY(y));
            return;
        }
        int y = Math.clamp(aim.getY() + raised + steps, level.getMinY(), level.getMaxY());
        if (steps != 0) raised = y - aim.getY();
        target = aim.atY(y);
    }

    /** Only if it is still in the world and not too large. */
    private static void change(Placement wanted) {
        BlockBox it = wanted.box();
        if (it.minX() - wanted.limit().minX() == box.minX() - limit.minX() && it.height() == box.height() && !wanted.limit().equals(limit)) {
            // It keeps its size, so it stops at the end of the world.
            int up = Math.max(level.getMinY() - it.minY(), 0);
            wanted = wanted.moved(0, up > 0 ? up : Math.min(level.getMaxY() - it.maxY(), 0), 0);
        } else {
            wanted = wanted.withBox(new BlockBox(it.minX(), Math.clamp(it.minY(), level.getMinY(), level.getMaxY()), it.minZ(), it.maxX(), Math.clamp(it.maxY(), level.getMinY(), level.getMaxY()), it.maxZ()));
        }
        tooLarge = isTooLarge(wanted.box());
        if (tooLarge || wanted.equals(current())) return;
        box = wanted.box();
        limit = wanted.limit();
        turns = wanted.turns();
        if (selection.getPlacement() != null) selection.getOnChange().accept(wanted);
    }

    private static void turn(int quarters) {
        if (!current().equals(turned)) {
            unturned = current();
            turnedBy = 0;
        }
        turnedBy = Math.floorMod(turnedBy + quarters, 4);
        change(unturned.turned(turnedBy));
        fittings.getTurn().follow(turns);
        turned = current();
    }

    private static boolean isTooLarge(BlockBox box) { return !selection.allows(box); }

    private static void pull(Minecraft client, Sight sight) {
        if (held != null && !client.options.keyAttack.isDown()) {
            if (heldStill && held.kind() == Handle.Kind.TURN) turn(1);
            held = null;
            fittings.getTurn().hold(0);
            tooLarge = false;
        }
        view = sight;
        if (held == null) {
            if (scrolledAt != null && scrolledAt.distanceTo(sight.direction()) < SAME) return;
            scrolledAt = null;
            rest = Vec3.ZERO;
            hovered = Fittings.find(boundsOf(box), sight, selection.getPlacement() != null, hovered);
            if (hovered == null) tooLarge = false;
            return;
        }
        if (held.kind() == Handle.Kind.TURN) {
            double angle = angle(sight);
            if (Double.isNaN(angle)) return;
            int quarters = (int) Math.round(Math.IEEEremainder(angle - heldAlong, 2 * Math.PI) / (Math.PI / 2));
            int by = Math.floorMod(quarters - (turns - heldStart.turns()), 4);
            // Whoever turns it only a little and lets go did not want a click.
            if (Math.abs(Math.IEEEremainder(angle - heldAlong, 2 * Math.PI)) > .1) heldStill = false;
            if (by != 0) turn(by == 3 ? -1 : by);
            fittings.getTurn().hold(Math.IEEEremainder(angle - heldAlong - (turns - heldStart.turns()) * Math.PI / 2, 2 * Math.PI));
        } else if (held.isFree()) {
            Vec3 place = follow(sight);
            if (place == null) return;
            change(held.move(heldStart, (int) Math.round(place.x - heldPlace.x), (int) Math.round(place.y - heldPlace.y), (int) Math.round(place.z - heldPlace.z)));
        } else {
            double along = slide(sight);
            if (Double.isNaN(along)) return;
            int blocks = (int) Math.round(along - heldAlong);
            change(held.move(heldStart, held.x() * blocks, held.y() * blocks, held.z() * blocks));
        }
    }

    private static Vec3 directionOf(Handle handle) { return new Vec3(handle.x(), handle.y(), handle.z()); }

    private static void grab(Sight sight) {
        held = hovered;
        fittings.focus(held);
        heldStart = current();
        heldStill = true;
        heldAt = Fittings.place(held, boundsOf(box));
        Vec3 way = heldAt.subtract(sight.eye());
        if (held.kind() == Handle.Kind.TURN) {
            heldAlong = angle(sight);
        } else if (held.isFree()) {
            heldAhead = sight.direction().y < -.85;
            heldDistance = heldAhead ? -way.y : way.horizontalDistance();
            heldPlace = follow(sight);
        } else {
            heldAhead = Math.abs(sight.direction().dot(directionOf(held))) > .92;
            heldDistance = way.length();
            heldAlong = slide(sight);
        }
    }

    /** Where on the ring they look, clockwise as seen from above. NaN if they do not look at its height. */
    private static double angle(Sight sight) {
        Vec3 middle = Fittings.place(Handle.RING, boundsOf(box));
        Vec3 place = sight.at(middle.y, RANGE * 2);
        return place == null ? Double.NaN : Math.atan2(place.z - middle.z, place.x - middle.x);
    }

    /** Where a corner is pulled to: on an upright wall around the player, or on the ground if they look down at it. Null if that is too far away. */
    private static Vec3 follow(Sight sight) {
        return heldAhead ? sight.at(heldAt.y, Sight.reach(heldDistance)) : sight.around(heldDistance);
    }

    /** How far a side is pulled. If they look straight at it, it keeps its distance to them, so they can push it by flying. */
    private static double slide(Sight sight) {
        Vec3 way = directionOf(held);
        return heldAhead ? sight.eye().add(sight.direction().scale(heldDistance)).subtract(heldAt).dot(way) : sight.along(heldAt, way);
    }

    private static AABB boundsOf(BlockBox box) { return new AABB(box.minX(), box.minY(), box.minZ(), box.maxX() + 1, box.maxY() + 1, box.maxZ() + 1); }

    private static BlockBox between(BlockPos a, BlockPos b) {
        return BlockBox.between(a.getX(), a.getY(), a.getZ(), b.getX(), b.getY(), b.getZ());
    }

    private static void draw(Sight sight, double seconds) {
        // As wide as the outline of a block, which is wider on large screens.
        float line = Minecraft.getInstance().gameRenderer.gameRenderState().windowRenderState.appropriateLineWidth;
        if (target != null && (step == Step.FIRST || step == Step.SECOND)) {
            var outline = Gizmos.cuboid(new AABB(target).inflate(.004), GizmoStyle.stroke(0xffffffff, line));
            if (!target.equals(aim)) {
                // Also below the ground, and with a line to the block that belongs to it.
                outline.setAlwaysOnTop();
                Gizmos.line(Vec3.atCenterOf(aim), Vec3.atCenterOf(target), 0xffffffff, line).setAlwaysOnTop();
            }
        }
        BlockBox now = box;
        if (step == Step.FIRST) now = selection.getPrevious();
        if (now == null) return;
        AABB goal = boundsOf(now);
        if (shown == null) shown = goal;
        double part = 1 - Math.exp(-seconds * 22);
        shown = new AABB(Mth.lerp(part, shown.minX, goal.minX), Mth.lerp(part, shown.minY, goal.minY), Mth.lerp(part, shown.minZ, goal.minZ),
            Mth.lerp(part, shown.maxX, goal.maxX), Mth.lerp(part, shown.maxY, goal.maxY), Mth.lerp(part, shown.maxZ, goal.maxZ));
        boolean placing = selection.getPlacement() != null;
        drawFrame(shown.inflate(.01), placing ? 0x14 : 0x38);
        if (step != Step.ADJUST) return;
        Handle active = held != null ? held : hovered;
        // How far they can pull.
        if (placing && active != null && active.isSize() && !box.equals(limit)) Gizmos.cuboid(boundsOf(limit).inflate(.005), GizmoStyle.stroke(0x90ffffff, line));
        fittings.draw(shown, active, held != null, placing, sight.eye(), it -> sees(sight.eye(), it), level, seconds);
    }

    /** The edges are thin bars, because some shaders draw every line equally thin. */
    private static void drawFrame(AABB box, int alpha) {
        Gizmos.cuboid(box, GizmoStyle.fill(alpha << 24 | GREEN));
        double half = Fittings.thickness(box, Minecraft.getInstance().gameRenderer.mainCamera().position());
        // The lower edges lie on the ground instead of half inside of it.
        for (double y : new double[] {box.minY + half, box.maxY}) {
            for (double z : new double[] {box.minZ, box.maxZ}) Shapes.addBar(new AABB(box.minX, y, z, box.maxX, y, z).inflate(half), GREEN);
            for (double x : new double[] {box.minX, box.maxX}) Shapes.addBar(new AABB(x, y, box.minZ, x, y, box.maxZ).inflate(half), GREEN);
        }
        for (double x : new double[] {box.minX, box.maxX}) for (double z : new double[] {box.minZ, box.maxZ}) {
            Shapes.addBar(new AABB(x, box.minY, z, x, box.maxY, z).inflate(half), GREEN);
        }
    }

    /** Instead of what Minecraft does with its keys. */
    public static void handleKeys(Minecraft client) {
        boolean attack = pressed(client.options.keyAttack);
        boolean use = pressed(client.options.keyUse);
        // Otherwise it would all happen afterwards.
        for (KeyMapping key : client.options.keyMappings) while (key.consumeClick()) {}
        if (attack) choose(client);
        else if (use && step == Step.ADJUST && held == null) {
            click(client);
            finish();
        }
    }

    private static boolean pressed(KeyMapping key) {
        boolean pressed = false;
        while (key.consumeClick()) pressed = true;
        return pressed;
    }

    private static void click(Minecraft client) {
        client.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1f));
    }

    private static void choose(Minecraft client) {
        // Not even one frame yet.
        if (step != Step.ADJUST && target == null || step == Step.ADJUST && hovered == null) return;
        click(client);
        var sight = new Sight(client.getCameraEntity().getEyePosition(), client.getCameraEntity().getLookAngle());
        switch (step) {
            case FIRST -> {
                first = target;
                box = between(first, first);
                shown = boundsOf(box);
                raised = 0;
                step = Step.SECOND;
            }
            case SECOND -> {
                if (tooLarge) return;
                heldAlong = sight.along(Vec3.atCenterOf(aim), UP);
                step = Step.HEIGHT;
            }
            case HEIGHT -> {
                if (tooLarge) return;
                step = Step.ADJUST;
            }
            case ADJUST -> grab(sight);
        }
    }

    /** A small sheet of paper that says what to do. */
    private static void drawHint(GuiGraphicsExtractor g) {
        if (selection == null) return;
        var font = Minecraft.getInstance().font;
        var skin = Skins.active();
        var colors = skin.getPage();
        var lines = new ArrayList<String>();
        lines.add(TextLayout.fit(selection.getTitle().getString(), WIDTH - 12, font::width));
        lines.add(text(tooLarge ? "large" : switch (step) {
            case FIRST -> "first";
            case SECOND -> "second";
            case HEIGHT -> "top";
            case ADJUST -> hovered == null ? "adjust" : switch (hovered.kind()) {
                case SIZE -> "handle";
                case MOVE -> hovered.equals(Handle.MIDDLE) ? "middle" : "move";
                case TURN -> "turn";
            };
        }));
        if (step == Step.FIRST) lines.add(raised == 0 ? text("height") : text(raised > 0 ? "higher" : "lower", Math.abs(raised)));
        else if (box != null) lines.add(Component.translatable("bookbinder.selection.size", box.width(), box.height(), box.depth()).getString());
        if (step == Step.ADJUST) lines.add(text("done", Minecraft.getInstance().options.keyUse.getTranslatedKeyMessage()));
        lines.add(text("cancel", InputConstants.getKey("key.keyboard.escape").getDisplayName()));
        int width = Math.max(WIDTH, lines.stream().mapToInt(font::width).max().orElse(0) + 12);
        int x = (g.guiWidth() - width) / 2;
        int y = 6;
        skin.note(g, x, y, width, 8 + lines.size() * 10, 1);
        for (int i = 0; i < lines.size(); i++) {
            int color = i == 0 ? colors.heading() : i > 1 ? colors.muted() : tooLarge ? skin.getNo() : colors.text();
            g.text(font, lines.get(i), x + (width - font.width(lines.get(i))) / 2, y + 5 + i * 10, color, colors.shadow());
        }
    }

    private static String text(String key, Object... values) { return Component.translatable("bookbinder.selection." + key, values).getString(); }
}
