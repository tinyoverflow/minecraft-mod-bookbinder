package me.tinyoverflow.bookbinder.api.widget;

import com.mojang.math.Transformation;
import me.tinyoverflow.bookbinder.internal.Errors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.BlockModelResolver;
import net.minecraft.client.renderer.entity.DisplayRenderer;
import net.minecraft.client.renderer.entity.state.BlockDisplayEntityRenderState;
import net.minecraft.client.renderer.entity.state.DisplayEntityRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.ItemDisplayEntityRenderState;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Vector3f;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Blocks and items on the display entities of the game. Nothing is added to a world, so it works without one. */
final class Exhibit {
    private static final Logger LOGGER = LoggerFactory.getLogger("bookbinder");
    private static final Display.RenderState PLAIN = new Display.RenderState(Display.GenericInterpolator.constant(Transformation.IDENTITY),
        Display.BillboardConstraints.FIXED, -1, Display.FloatInterpolator.constant(0), Display.FloatInterpolator.constant(0), -1);
    /** Otherwise the log would fill up with every frame. */
    private static Object broken;

    private Exhibit() {}

    /** Null if it has no model. */
    static BlockDisplayEntityRenderState of(BlockState block) {
        if (block == broken) return null;
        try {
            var state = plain(new BlockDisplayEntityRenderState(), EntityTypes.BLOCK_DISPLAY);
            new BlockModelResolver(Minecraft.getInstance().getModelManager()).update(state.blockModel, block, DisplayRenderer.BLOCK_DISPLAY_CONTEXT);
            return state.hasSubState() ? state : null;
        } catch (Throwable e) {
            if (Errors.isFatal(e)) throw e;
            fail(block, e);
            return null;
        }
    }

    /** Null if it has no model. */
    static ItemDisplayEntityRenderState of(ItemStack item) {
        if (item.getItem() == broken) return null;
        var minecraft = Minecraft.getInstance();
        try {
            var state = plain(new ItemDisplayEntityRenderState(), EntityTypes.ITEM_DISPLAY);
            // In a frame, flat items and blocks look in the same direction.
            minecraft.getItemModelResolver().updateForTopItem(state.item, item, ItemDisplayContext.FIXED, minecraft.level, minecraft.player, 0);
            return state.hasSubState() ? state : null;
        } catch (Throwable e) {
            if (Errors.isFatal(e)) throw e;
            fail(item.getItem(), e);
            return null;
        }
    }

    static ModelReader.Bounds boundsOf(EntityRenderState state) {
        var bounds = ModelReader.boundsOf(ModelReader.read(state));
        return bounds != null ? bounds : new ModelReader.Bounds(new Vector3f(), new Vector3f(.5f));
    }

    private static <S extends DisplayEntityRenderState> S plain(S state, EntityType<?> type) {
        state.entityType = type;
        state.renderState = PLAIN;
        state.lightCoords = LightCoordsUtil.FULL_BRIGHT;
        return state;
    }

    private static void fail(Object what, Throwable e) {
        broken = what;
        LOGGER.error("{} cannot be shown", what, e);
    }
}
