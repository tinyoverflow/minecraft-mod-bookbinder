package me.tinyoverflow.bookbinder.example;

import java.util.List;

/** What {@code mobs.xml} shows. */
public final class MobModel {
    /** @param drop the id of an item */
    public record Mob(String name, String drop, int health, String text) {}

    public final List<Mob> mobs = List.of(
        new Mob("Skeleton", "minecraft:bone", 20, "Shoots arrows from a distance. Burns in the sun."),
        new Mob("Zombie", "minecraft:rotten_flesh", 20, "Slow, but it calls others for help."),
        new Mob("Spider", "minecraft:string", 16, "Climbs walls. Peaceful during the day."),
        new Mob("Creeper", "minecraft:gunpowder", 20, "Quiet until it is too late. Cats keep it away."),
        new Mob("Enderman", "minecraft:ender_pearl", 40, "Do not look into its eyes. It dislikes water."),
        new Mob("Blaze", "minecraft:blaze_rod", 20, "Lives in Nether fortresses and throws fire. Snowballs hurt it."));
    public Mob selected = mobs.getFirst();
    public boolean explained = true;

    public double getShare() {
        return selected.health() / 40.0;
    }
}
