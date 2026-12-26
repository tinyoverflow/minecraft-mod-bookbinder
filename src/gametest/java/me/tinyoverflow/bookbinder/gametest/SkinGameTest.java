package me.tinyoverflow.bookbinder.gametest;

import me.tinyoverflow.bookbinder.api.BookColor;
import me.tinyoverflow.bookbinder.api.Design;
import me.tinyoverflow.bookbinder.api.Skins;
import me.tinyoverflow.bookbinder.internal.Config;
import me.tinyoverflow.bookbinder.internal.PackSkin;
import me.tinyoverflow.bookbinder.internal.PaperSkin;
import me.tinyoverflow.bookbinder.internal.SkinManager;
import java.io.ByteArrayInputStream;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Optional;
import java.util.function.BiFunction;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceMetadata;

/** Checks the choice of design and that no resource pack can break the book. */
public class SkinGameTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        context.runOnClient(client -> {
            adoptsOnlyOnce();
            hasEveryDesign();
            ignoresServerPacks(client.getResourceManager());
            survivesBrokenPacks(client.getResourceManager());
            Config.get().setDesign(Design.LIGHT);
            hasPaperForEveryNumber(client.getResourceManager());
        });
        for (Design design : Design.values()) {
            context.runOnClient(client -> Config.get().setDesign(design));
            context.setScreen(Notes::new);
            context.waitTick();
            context.takeScreenshot("note-" + design.name().toLowerCase(Locale.ROOT));
        }
        context.runOnClient(client -> Config.get().setDesign(Design.LIGHT));
        context.setScreen(TitleScreen::new);
    }

    /** Paper and bars in all sizes. */
    private static final class Notes extends Screen {
        private Notes() {
            super(Component.literal("Notes"));
        }

        @Override
        public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
            super.extractRenderState(g, mouseX, mouseY, delta);
            var skin = Skins.active();
            skin.note(g, 10, 10, 160, 32, 0);
            skin.bar(g, 18, 22, 144, 6, 0, 0, BookColor.GOLD);
            skin.note(g, 10, 50, 160, 32, 1);
            skin.bar(g, 18, 62, 144, 6, .5, 0, BookColor.GOLD);
            skin.note(g, 10, 90, 160, 32, 2);
            skin.bar(g, 18, 102, 144, 6, 1, 0, BookColor.GREEN);
            skin.note(g, 10, 130, 160, 32, -1);
            // Higher than the pattern
            skin.note(g, 180, 10, 160, 300, 3);
        }
    }

    private static void hasPaperForEveryNumber(ResourceManager manager) {
        for (String variant : new String[] {"light", "dark"}) {
            for (int number : new int[] {0, 1, 2, 3, 4, 5, 6, -1}) {
                var texture = PaperSkin.crumple(variant, number);
                check(manager.getResource(texture).isPresent(), "Missing: " + texture);
            }
        }
    }

    private static void adoptsOnlyOnce() {
        check(Skins.getDesign() == Design.DARK, "The design of the example mod was not adopted");
        Config.get().setDesign(Design.LIGHT);
        Skins.adoptDesign(Design.DARK);
        check(Skins.getDesign() == Design.LIGHT, "The choice of the player was replaced");
    }

    private static void hasEveryDesign() {
        check(Skins.active() instanceof PaperSkin, "No light book");
        var light = Skins.active();
        Config.get().setDesign(Design.DARK);
        check(Skins.active() instanceof PaperSkin && Skins.active() != light, "No dark book");
        Config.get().setDesign(Design.PACK);
        check(Skins.active() instanceof PackSkin, "No book from the resource pack");
    }

    private static void ignoresServerPacks(ResourceManager real) {
        for (PackSource source : new PackSource[] {PackSource.SERVER, PackSource.WORLD}) {
            SkinManager.reload(changed(real, "textures/gui/sprites/container/slot.png", resource -> new Resource(from(resource.source(), source), resource::open)));
            check(Skins.isServerOverride() && Skins.active() instanceof PaperSkin, "A server pack is used");
        }
        SkinManager.reload(real);
        check(!Skins.isServerOverride() && Skins.active() instanceof PackSkin, "Still protected after leaving");
    }

    /** An exception here would make Minecraft deselect all resource packs. */
    private static void survivesBrokenPacks(ResourceManager real) {
        SkinManager.reload(changed(real, "textures/gui/sprites/popup/background.png", resource -> new Resource(resource.source(), resource::open,
            () -> ResourceMetadata.fromJsonStream(new ByteArrayInputStream("{ broken".getBytes(StandardCharsets.UTF_8))))));
        check(Skins.active() instanceof PaperSkin, "A broken pack is used");
        SkinManager.reload(real);
        check(Skins.active() instanceof PackSkin, "The pack design does not come back");
    }

    private interface Change {
        Resource apply(Resource resource);
    }

    private static ResourceManager changed(ResourceManager real, String path, Change change) {
        return replaced(ResourceManager.class, real, "getResource", (result, arguments) ->
            ((Identifier) arguments[0]).getPath().equals(path) ? ((Optional<?>) result).map(it -> change.apply((Resource) it)) : result);
    }

    private static PackResources from(PackResources real, PackSource source) {
        var location = new PackLocationInfo("foreign", Component.literal("foreign"), source, Optional.empty());
        return replaced(PackResources.class, real, "location", (result, arguments) -> location);
    }

    /** The real object, except that one method returns something else. */
    private static <T> T replaced(Class<T> type, T real, String method, BiFunction<Object, Object[], Object> change) {
        return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[] {type}, (proxy, called, arguments) -> {
            // Default methods such as getResourceOrThrow have to call the changed method.
            if (called.isDefault()) return InvocationHandler.invokeDefault(proxy, called, arguments);
            try {
                Object result = called.invoke(real, arguments);
                return called.getName().equals(method) ? change.apply(result, arguments) : result;
            } catch (InvocationTargetException e) {
                throw e.getCause();
            }
        }));
    }

    static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
