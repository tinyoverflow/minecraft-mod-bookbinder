package me.tinyoverflow.bookbinder.api.widget;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;
import me.tinyoverflow.bookbinder.api.Area;
import me.tinyoverflow.bookbinder.api.Pen;
import net.minecraft.client.gui.components.PlayerFaceExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.world.entity.player.PlayerSkin;
import org.joml.Matrix3x2f;
import org.joml.Vector3f;

/**
 * The flat face of a mob or a player, for example for lists. Many of them cost far less than an {@link EntityView}.
 * It is made of the model and works for every mob. Those without a head, like slimes, are shown completely. Mobs need a world, players do not.
 */
public final class EntityFace extends BookWidget {
    /** The game wants whole pixels of the texture, but its size is unknown here. This is a multiple of all usual ones. */
    private static final int FINE = 1 << 14;
    /** Height of a face compared to its width. */
    private static final float TALLEST = 2.1f;

    private final Supplier<BookEntity> entity;
    private final int size;
    private final Figure figure = new Figure();
    private List<Piece> pieces = List.of();
    private boolean shown;
    private BooleanSupplier outerLayer = () -> true;

    /** Turns a picture of the size 1 x 1 into a side of the head. */
    private record Piece(Matrix3x2f place, ModelReader.Side side, float u0, float u1, float v0, float v1) {}

    public EntityFace(Supplier<BookEntity> entity) {
        this(entity, 16);
    }

    /** @param size width and height. Multiples of 8 are the sharpest */
    public EntityFace(Supplier<BookEntity> entity, int size) {
        super(new Area(0, 0, size, size));
        this.entity = entity;
        this.size = size;
    }

    /**
     * Whether players have the second layer of their skin, for example hats and jackets. True at the beginning.
     * Mobs do not change.
     */
    public EntityFace setOuterLayer(BooleanSupplier outerLayer) {
        this.outerLayer = outerLayer;
        return this;
    }

    @Override
    public void draw(Pen pen, float delta) {
        BookEntity who = entity.get();
        shown = false;
        if (who == null) return;
        var g = pen.getGraphics();
        PlayerSkin skin = Figure.skinOf(who);
        if (skin != null) {
            shown = true;
            PlayerFaceExtractor.extractRenderState(g, skin.body().texturePath(), getArea().x(), getArea().y(), size, outerLayer.getAsBoolean(), false, -1);
            return;
        }
        if (figure.show(who)) pieces = flatten();
        shown = !pieces.isEmpty();
        if (!shown) EntityView.drawUnknown(pen, new Area(getArea().x(), getArea().y(), size, size));
        pen.clip(new Area(getArea().x(), getArea().y(), size, size), () -> pieces.forEach(piece -> draw(pen, piece)));
    }

    private void draw(Pen pen, Piece piece) {
        var g = pen.getGraphics();
        g.pose().pushMatrix();
        g.pose().translate(getArea().x(), getArea().y());
        g.pose().mul(piece.place);
        g.blit(RenderPipelines.GUI_TEXTURED, piece.side.texture(), 0, 0, piece.u0 * FINE, piece.v0 * FINE, 1, 1, Math.round((piece.u1 - piece.u0) * FINE), Math.round((piece.v1 - piece.v0) * FINE), FINE, FINE, piece.side.color());
        g.pose().popMatrix();
    }

    /** Whether the face was visible the last time. */
    public boolean isShown() { return shown; }

    private List<Piece> flatten() {
        var state = figure.extract(true);
        if (state == null) return List.of();
        var head = ModelReader.headOf(ModelReader.read(state));
        // Feathers and the like that are seen from the edge would only make the face smaller.
        var front = new ArrayList<>(head.stream().filter(it -> it.texture() != null && it.normal().z > .2f && it.corners().length == 4 && isWide(it)).toList());
        var bounds = ModelReader.boundsOf(front);
        if (bounds == null) return List.of();
        // Below the face of a horse there is a long neck. The rest of it is cut off.
        float half = Math.max(.01f, Math.max(bounds.half().x, Math.min(bounds.half().y, bounds.half().x * TALLEST)));
        float middle = bounds.middle().y + Math.max(0, bounds.half().y - half);
        float scale = size / 2f / half;
        // What is drawn last covers the rest. Eyes and the like lie exactly on the head and stay in their order.
        front.sort(Comparator.comparingInt(it -> Math.round(depthOf(it) * 1000)));
        var all = new ArrayList<Piece>();
        for (ModelReader.Side side : front) {
            var flat = new Vector3f[4];
            for (int i = 0; i < 4; i++) {
                Vector3f corner = side.corners()[i];
                flat[i] = new Vector3f((corner.x - bounds.middle().x) * scale + size / 2f, (middle - corner.y) * scale + size / 2f, 0);
            }
            Piece piece = pieceOf(side, flat, 1, 0, 2);
            all.add(piece.place.determinant() > 0 ? piece : pieceOf(side, flat, 0, 1, 3));
        }
        return List.copyOf(all);
    }

    private static boolean isWide(ModelReader.Side side) {
        float least = Float.MAX_VALUE;
        float most = -Float.MAX_VALUE;
        for (Vector3f corner : side.corners()) {
            least = Math.min(least, corner.x);
            most = Math.max(most, corner.x);
        }
        return most - least > .01f;
    }

    private static float depthOf(ModelReader.Side side) {
        float sum = 0;
        for (Vector3f corner : side.corners()) sum += corner.z;
        return sum / side.corners().length;
    }

    private static Piece pieceOf(ModelReader.Side side, Vector3f[] flat, int start, int right, int down) {
        var place = new Matrix3x2f(flat[right].x - flat[start].x, flat[right].y - flat[start].y, flat[down].x - flat[start].x, flat[down].y - flat[start].y, flat[start].x, flat[start].y);
        return new Piece(place, side, side.u()[start], side.u()[right], side.v()[start], side.v()[down]);
    }
}
