package me.tinyoverflow.bookbinder.api.widget;

import java.util.UUID;
import me.tinyoverflow.bookbinder.api.Animations;
import me.tinyoverflow.bookbinder.internal.BookClock;
import me.tinyoverflow.bookbinder.internal.Errors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.ClientAvatarEntity;
import net.minecraft.client.entity.ClientMannequin;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.BlockDisplayEntityRenderState;
import net.minecraft.client.renderer.entity.state.EnderDragonRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.world.item.component.ResolvableProfile;
import org.joml.Quaternionf;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Finds or creates the entity that belongs to a {@link BookEntity}, and remembers it. */
final class Figure {
    private static final Logger LOGGER = LoggerFactory.getLogger("bookbinder");

    private BookEntity shown;
    private ClientLevel level;
    private Entity entity;
    /** Not part of the world, so nothing moves it. */
    private boolean created;

    /** Wears the skin of a player who may be anywhere. It never gets a tick, so it has to ask for the skin itself. */
    private static final class Player extends ClientMannequin {
        private final UUID id;

        private Player(ClientLevel level, UUID id) {
            super(level, Minecraft.getInstance().playerSkinRenderCache());
            this.id = id;
        }

        @Override
        public PlayerSkin getSkin() {
            // The constructor of the game may already ask.
            return id == null ? DEFAULT_SKIN : skinOf(id);
        }
    }

    static PlayerSkin skinOf(UUID id) {
        var minecraft = Minecraft.getInstance();
        var connection = minecraft.getConnection();
        // The server may have given them another skin.
        var info = connection == null ? null : connection.getPlayerInfo(id);
        return info != null ? info.getSkin() : minecraft.playerSkinRenderCache().getOrDefault(ResolvableProfile.createUnresolved(id)).playerSkin();
    }

    /** The skin if it is a player, otherwise null. Does not need a world. */
    static PlayerSkin skinOf(BookEntity who) {
        var minecraft = Minecraft.getInstance();
        if (who.subject instanceof UUID id) return skinOf(id);
        if (who.subject instanceof ClientAvatarEntity avatar) return avatar.getSkin();
        if (who.subject != EntityTypes.PLAYER) return null;
        return minecraft.player != null ? minecraft.player.getSkin() : skinOf(minecraft.getUser().getProfileId());
    }

    boolean isCreated() { return created; }

    /** True if it is another entity than the last time. */
    boolean show(BookEntity who) {
        var minecraft = Minecraft.getInstance();
        // After death and in another dimension the player is a new entity.
        if (who.subject == EntityTypes.PLAYER) {
            boolean changed = entity != minecraft.player;
            shown = who;
            entity = minecraft.player;
            created = false;
            return changed;
        }
        if (who.equals(shown) && level == minecraft.level) return false;
        shown = who;
        level = minecraft.level;
        created = !(who.subject instanceof Entity);
        entity = who.subject instanceof Entity own ? own : level == null ? null : create(who);
        return true;
    }

    private Entity create(BookEntity who) {
        try {
            Entity one = who.subject instanceof UUID id ? new Player(level, id) : ((EntityType<?>) who.subject).create(level, EntitySpawnReason.LOAD);
            // Drawing asks for it. No entity of the world has a negative one.
            if (one != null) one.setId(-1);
            // Otherwise piglins tremble as if they were about to change.
            if (one instanceof Mob mob) mob.setNoAi(true);
            return one;
        } catch (Throwable e) {
            if (Errors.isFatal(e)) throw e;
            LOGGER.error("{} cannot be shown", who, e);
            return null;
        }
    }

    /** The dragon is built the other way round and has its own idea of where it looks. The front of blocks is in the north. */
    static Quaternionf front(EntityRenderState state) {
        if (state instanceof BlockDisplayEntityRenderState) return new Quaternionf().rotateY((float) Math.PI);
        return new Quaternionf().rotateY(state instanceof EnderDragonRenderState dragon ? (float) Math.toRadians(180 + dragon.getHistoricalPos(7).yRot()) : 0);
    }

    /** Looks to the front, null if it cannot be shown. */
    EntityRenderState extract(boolean outerLayer) {
        return extract(outerLayer, 0);
    }

    /** @param later so many ticks from now, only for figures that are not part of the world */
    EntityRenderState extract(boolean outerLayer, int later) {
        if (entity == null) return null;
        var minecraft = Minecraft.getInstance();
        // It never gets a tick. Mods with their own animations ask for the age and add the part of the tick, so without this they jump back 20 times a second.
        if (created && minecraft.player != null) entity.tickCount = minecraft.player.tickCount + later;
        try {
            var state = minecraft.getEntityRenderDispatcher().getRenderer(entity)
                .createRenderState(entity, created ? 1 : minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(false));
            state.shadowPieces.clear();
            state.outlineColor = 0;
            state.nameTag = null;
            state.scoreText = null;
            state.leashStates = null;
            state.displayFireAnimation = false;
            if (created) state.ageInTicks = Animations.areEnabled() ? BookClock.millis.getAsLong() % 3_600_000 / 50f + later : 0;
            if (state instanceof LivingEntityRenderState living) {
                living.bodyRot = living.yRot = living.xRot = 0;
                // On land, fish lie on their side.
                if (created && entity.getType().getCategory() == MobCategory.WATER_AMBIENT) living.isInWater = true;
            }
            if (!outerLayer && state instanceof AvatarRenderState avatar) {
                avatar.showHat = avatar.showJacket = avatar.showLeftSleeve = avatar.showRightSleeve = avatar.showLeftPants = avatar.showRightPants = false;
            }
            return state;
        } catch (Throwable e) {
            if (Errors.isFatal(e)) throw e;
            LOGGER.error("{} cannot be shown", shown, e);
            entity = null;
            return null;
        }
    }
}
