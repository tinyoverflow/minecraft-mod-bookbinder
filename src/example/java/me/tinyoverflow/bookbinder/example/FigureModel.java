package me.tinyoverflow.bookbinder.example;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.attributes.DefaultAttributes;

/** What {@code figures.xml} and {@code figure.xml} show. */
public final class FigureModel {
    /** @param entity a kind of mob, or the UUID of a player */
    public record Figure(String name, Object entity) {
        public boolean player() { return entity instanceof UUID || entity == EntityTypes.PLAYER; }
    }

    public final List<Figure> figures = new ArrayList<>();
    public Figure selected;
    public boolean outerLayer = true;

    public FigureModel() {
        // These do not have to be on the server.
        figures.add(new Figure("Notch", UUID.fromString("069a79f4-44e9-4726-a5be-fca90e38aaf5")));
        figures.add(new Figure("jeb_", UUID.fromString("853c80ef-3c37-49fd-aa49-938b674adae6")));
        BuiltInRegistries.ENTITY_TYPE.stream().filter(FigureModel::isAlive).map(it -> new Figure(it.getDescription().getString(), it)).sorted(Comparator.comparing(Figure::name)).forEach(figures::add);
        selected = figures.stream().filter(it -> it.entity == EntityTypes.CREEPER).findFirst().orElseThrow();
    }

    private static boolean isAlive(EntityType<?> type) {
        return DefaultAttributes.hasSupplier(type) && type != EntityTypes.MANNEQUIN;
    }
}
