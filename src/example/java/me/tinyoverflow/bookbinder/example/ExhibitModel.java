package me.tinyoverflow.bookbinder.example;

import java.util.List;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** What {@code exhibits.xml} and {@code exhibit.xml} show, like a page of a handbook. */
public final class ExhibitModel {
    /** @param block null if it cannot be placed */
    public record Exhibit(Item item, BlockState block) {
        public String name() { return item.getName(item.getDefaultInstance()).getString(); }
        public boolean placeable() { return block != null; }
    }

    public final List<Exhibit> exhibits = List.of(
        // Blocks can be shown in any of their states.
        new Exhibit(Items.FURNACE, Blocks.FURNACE.defaultBlockState().setValue(BlockStateProperties.LIT, true)),
        of(Blocks.CHEST), of(Blocks.CRAFTING_TABLE), of(Blocks.ANVIL), of(Blocks.HOPPER), of(Blocks.LECTERN), of(Blocks.ENCHANTING_TABLE), of(Blocks.BREWING_STAND),
        of(Blocks.GRASS_BLOCK), of(Blocks.OAK_STAIRS), of(Blocks.LANTERN), of(Blocks.CAMPFIRE), of(Blocks.CACTUS), of(Blocks.BEACON), of(Blocks.SHULKER_BOX), of(Blocks.DRAGON_HEAD),
        of(Items.DIAMOND_SWORD), of(Items.NETHERITE_PICKAXE), of(Items.BOW), of(Items.TRIDENT), of(Items.SHIELD), of(Items.COMPASS), of(Items.ENCHANTED_BOOK), of(Items.APPLE));
    public Exhibit selected = exhibits.getFirst();

    private static Exhibit of(Block block) { return new Exhibit(block.asItem(), block.defaultBlockState()); }
    private static Exhibit of(Item item) { return new Exhibit(item, null); }
}
