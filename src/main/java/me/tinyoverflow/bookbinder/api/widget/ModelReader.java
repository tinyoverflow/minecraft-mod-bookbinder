package me.tinyoverflow.bookbinder.api.widget;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.io.IOException;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import me.tinyoverflow.bookbinder.internal.Errors;
import me.tinyoverflow.bookbinder.internal.mixin.RenderSetupAccessor;
import me.tinyoverflow.bookbinder.internal.mixin.RenderTypeAccessor;
import me.tinyoverflow.bookbinder.internal.mixin.TextureBindingAccessor;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.MeshView;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.entity.state.DisplayEntityRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.UvMapping;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.geometry.ItemQuads;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Lets the game draw a figure and writes down its surfaces instead. So nobody has to know how large a mob is or where its head is,
 * and it works with those of other mods and with resource packs too.
 */
final class ModelReader {
    private static final Logger LOGGER = LoggerFactory.getLogger("bookbinder");
    private static final boolean HAS_MESHES = FabricLoader.getInstance().isModLoaded("fabric-renderer-api-v1");
    /** The usual names, also below other parts. */
    private static final Pattern HEAD = Pattern.compile("(^|/)(center_)?head(_parts)?(/|$)");

    /** One side of a cube, or of a block or an item, then without a texture. x goes to the right, y up and z to the viewer. */
    record Side(Vector3f[] corners, float[] u, float[] v, Vector3f normal, Identifier texture, int color, boolean head) {}

    /** Middle and half the size. */
    record Bounds(Vector3f middle, Vector3f half) {}

    private final List<Side> sides = new ArrayList<>();
    private final Map<Identifier, NativeImage> images = new HashMap<>();

    private ModelReader() {}

    /** Empty if it does not consist of such models. */
    static List<Side> read(EntityRenderState state) {
        var reader = new ModelReader();
        InvocationHandler[] handler = new InvocationHandler[1];
        // Has a lot of methods for all kinds of things, and only one matters here.
        var collector = (SubmitNodeCollector) Proxy.newProxyInstance(ModelReader.class.getClassLoader(), new Class<?>[] {SubmitNodeCollector.class}, (proxy, method, args) -> handler[0].invoke(proxy, method, args));
        handler[0] = (proxy, method, args) -> {
            // Blocks, items, mushrooms, the pumpkin of a snow golem, and what a mob holds. The Fabric API has its own variants with more arguments.
            if (method.getName().equals("submitBlockModel") || method.getName().equals("submitItem")) {
                for (Object arg : args) reader.addQuadsOf((PoseStack) args[0], arg);
                return null;
            }
            if (method.isDefault()) return InvocationHandler.invokeDefault(proxy, method, args);
            // Portals to the end. Mobs draw their beams and leashes that way, which do not count.
            if (method.getName().equals("submitCustomGeometry") && state instanceof DisplayEntityRenderState) {
                ((SubmitNodeCollector.CustomGeometryRenderer) args[2]).render(((PoseStack) args[0]).last(), reader.corners());
            }
            if (method.getName().equals("submitModel")) reader.add((Model<?>) args[0], args[1], (PoseStack) args[2], (RenderType) args[3], (int) args[6], (UvMapping) args[7]);
            if (method.getName().equals("submitMovingBlock")) reader.addBox((PoseStack) args[0]);
            if (method.getName().equals("toString")) return "ModelReader";
            return method.getName().equals("order") ? proxy : null;
        };
        try {
            var poses = new PoseStack();
            poses.mulPose(new Matrix4f().rotation(Figure.front(state)));
            Minecraft.getInstance().getEntityRenderDispatcher().submit(state, new CameraRenderState(), 0, 0, 0, poses, collector);
        } catch (Throwable e) {
            if (Errors.isFatal(e)) throw e;
            LOGGER.warn("The model of {} is not readable", state.entityType, e);
        }
        reader.images.values().forEach(NativeImage::close);
        return reader.sides;
    }

    /** Only the head, if there is one. */
    static List<Side> headOf(List<Side> sides) {
        var head = sides.stream().filter(Side::head).toList();
        return head.isEmpty() ? sides : head;
    }

    /** Null if there is nothing. */
    static Bounds boundsOf(List<Side> sides) {
        if (sides.isEmpty()) return null;
        var least = new Vector3f(Float.MAX_VALUE);
        var most = new Vector3f(-Float.MAX_VALUE);
        for (Side side : sides) for (Vector3f corner : side.corners) {
            least.min(corner);
            most.max(corner);
        }
        return new Bounds(new Vector3f(least).add(most).mul(.5f), new Vector3f(most).sub(least).mul(.5f));
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private void add(Model model, Object state, PoseStack poses, RenderType type, int color, UvMapping mapping) {
        Identifier texture = textureOf(type);
        // Moving shimmers have no place on a flat picture and do not make anything larger.
        if (texture == null || color >>> 24 == 0 || type.toString().contains("glint") || type.toString().contains("swirl")) return;
        model.setupAnim(state);
        model.root().visit(poses, (pose, path, index, cube) -> {
            if (!isVisible(model.root(), path)) return;
            boolean head = HEAD.matcher(path).find();
            for (ModelPart.Polygon polygon : cube.polygons) {
                int count = polygon.vertices().length;
                var corners = new Vector3f[count];
                var u = new float[count];
                var v = new float[count];
                for (int i = 0; i < count; i++) {
                    ModelPart.Vertex vertex = polygon.vertices()[i];
                    corners[i] = pose.pose().transformPosition(vertex.worldX(), vertex.worldY(), vertex.worldZ(), new Vector3f());
                    u[i] = mapping == null ? vertex.u() : mapping.getU(vertex.u());
                    v[i] = mapping == null ? vertex.v() : mapping.getV(vertex.v());
                }
                if (isTransparent(texture, u, v)) continue;
                sides.add(new Side(corners, u, v, pose.transformNormal(polygon.normal(), new Vector3f()), texture, color, head));
            }
        });
    }

    /** Models are full of sides nobody sees. The hat of a witch still has the brim of a villager, for example. */
    private boolean isTransparent(Identifier texture, float[] u, float[] v) {
        NativeImage image = images.computeIfAbsent(texture, id -> {
            var resource = Minecraft.getInstance().getResourceManager().getResource(id);
            // Skins of players are not among the resources.
            if (resource.isEmpty()) return null;
            try (var in = resource.get().open()) {
                return NativeImage.read(in);
            } catch (IOException e) {
                return null;
            }
        });
        if (image == null) return false;
        float left = 1, right = 0, top = 1, bottom = 0;
        for (int i = 0; i < u.length; i++) {
            left = Math.min(left, u[i]);
            right = Math.max(right, u[i]);
            top = Math.min(top, v[i]);
            bottom = Math.max(bottom, v[i]);
        }
        int lastX = Math.min(image.getWidth(), Math.round(right * image.getWidth()));
        int lastY = Math.min(image.getHeight(), Math.round(bottom * image.getHeight()));
        for (int y = Math.max(0, Math.round(top * image.getHeight())); y < lastY; y++) {
            for (int x = Math.max(0, Math.round(left * image.getWidth())); x < lastX; x++) {
                if (image.getPixel(x, y) >>> 24 != 0) return false;
            }
        }
        return true;
    }

    private void addQuadsOf(PoseStack poses, Object model) {
        switch (model) {
            case ItemQuads quads -> addQuads(poses, quads.all());
            case List<?> parts -> {
                for (Object part : parts) if (part instanceof BlockStateModelPart quads) {
                    addQuads(poses, quads.getQuads(null));
                    for (Direction direction : Direction.values()) addQuads(poses, quads.getQuads(direction));
                }
            }
            case null -> {}
            default -> {
                if (HAS_MESHES) Meshes.add(this, poses, model);
            }
        }
    }

    /** On its own, because this part of the Fabric API is optional. */
    private static final class Meshes {
        static void add(ModelReader reader, PoseStack poses, Object model) {
            if (!(model instanceof MeshView mesh)) return;
            mesh.forEach(quad -> {
                var corners = new Vector3f[BakedQuad.VERTEX_COUNT];
                for (int i = 0; i < corners.length; i++) corners[i] = poses.last().pose().transformPosition(quad.copyPos(i, new Vector3f()));
                reader.addPlain(corners);
            });
        }
    }

    private void addQuads(PoseStack poses, List<BakedQuad> quads) {
        for (BakedQuad quad : quads) {
            var corners = new Vector3f[BakedQuad.VERTEX_COUNT];
            for (int i = 0; i < corners.length; i++) corners[i] = poses.last().pose().transformPosition(quad.position(i), new Vector3f());
            addPlain(corners);
        }
    }

    private void addBox(PoseStack poses) {
        var corners = new Vector3f[8];
        for (int i = 0; i < 8; i++) corners[i] = poses.last().pose().transformPosition(i & 1, i >> 1 & 1, i >> 2, new Vector3f());
        addPlain(corners);
    }

    /** Takes only the positions, which arrive transformed. */
    private VertexConsumer corners() {
        return (VertexConsumer) Proxy.newProxyInstance(ModelReader.class.getClassLoader(), new Class<?>[] {VertexConsumer.class}, (proxy, method, args) -> {
            if (method.isDefault()) return InvocationHandler.invokeDefault(proxy, method, args);
            if (method.getName().equals("addVertex")) addPlain(new Vector3f[] {new Vector3f((float) args[0], (float) args[1], (float) args[2])});
            return method.getReturnType().isInstance(proxy) ? proxy : null;
        });
    }

    private void addPlain(Vector3f[] corners) {
        sides.add(new Side(corners, new float[0], new float[0], new Vector3f(), null, -1, false));
    }

    /** Visiting does not care about that. */
    private static boolean isVisible(ModelPart root, String path) {
        ModelPart part = root;
        if (!part.visible) return false;
        for (String name : path.split("/")) {
            if (name.isEmpty()) continue;
            part = part.getChild(name);
            if (!part.visible) return false;
        }
        return !part.skipDraw;
    }

    private static Identifier textureOf(RenderType type) {
        var textures = ((RenderSetupAccessor) (Object) ((RenderTypeAccessor) type).bookbinder$state()).bookbinder$textures();
        return textures.get("Sampler0") instanceof TextureBindingAccessor binding ? binding.bookbinder$location() : null;
    }
}
