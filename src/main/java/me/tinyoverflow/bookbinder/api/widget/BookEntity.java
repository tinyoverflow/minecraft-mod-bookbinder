package me.tinyoverflow.bookbinder.api.widget;

import java.util.Objects;
import java.util.UUID;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;

/** Whom an {@link EntityView} or an {@link EntityFace} shows. */
public final class BookEntity {
    private static final BookEntity SELF = new BookEntity(EntityTypes.PLAYER);

    /** An EntityType, an Entity, or the UUID of a player. */
    final Object subject;

    private BookEntity(Object subject) {
        this.subject = Objects.requireNonNull(subject);
    }

    /** Any one of that kind. It is not part of the world. */
    public static BookEntity of(EntityType<?> type) {
        return type == EntityTypes.PLAYER ? SELF : new BookEntity(type);
    }

    /** Exactly this one, with everything it wears and holds. */
    public static BookEntity of(Entity entity) {
        return new BookEntity(entity);
    }

    /** Whoever is playing, with everything they wear and hold. */
    public static BookEntity player() {
        return SELF;
    }

    /**
     * Any player, only with their skin. They do not have to be on the server.
     * The game loads the skin in the background, until then it shows one of the usual ones.
     */
    public static BookEntity player(UUID id) {
        return new BookEntity(id);
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof BookEntity it && it.subject.equals(subject);
    }

    @Override
    public int hashCode() {
        return subject.hashCode();
    }

    @Override
    public String toString() {
        return "BookEntity[" + subject + "]";
    }
}
