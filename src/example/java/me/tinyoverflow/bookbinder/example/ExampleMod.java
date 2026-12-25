package me.tinyoverflow.bookbinder.example;

import me.tinyoverflow.bookbinder.api.Design;
import me.tinyoverflow.bookbinder.api.Skins;
import net.fabricmc.api.ClientModInitializer;

public final class ExampleMod implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        // Only needed if your mod had its own choice of design before. Otherwise leave it to the player.
        Skins.adoptDesign(Design.DARK);
    }
}
