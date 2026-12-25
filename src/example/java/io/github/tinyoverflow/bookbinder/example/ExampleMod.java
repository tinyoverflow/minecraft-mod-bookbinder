package io.github.tinyoverflow.bookbinder.example;

import io.github.tinyoverflow.bookbinder.api.Design;
import io.github.tinyoverflow.bookbinder.api.Skins;
import net.fabricmc.api.ClientModInitializer;

public final class ExampleMod implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        // Only needed if your mod had its own choice of design before. Otherwise leave it to the player.
        Skins.adoptDesign(Design.DARK);
    }
}
