package me.tinyoverflow.bookbinder.gametest;

import static me.tinyoverflow.bookbinder.gametest.SkinGameTest.check;

import java.util.List;
import me.tinyoverflow.bookbinder.api.Design;
import me.tinyoverflow.bookbinder.api.widget.TreeView;
import me.tinyoverflow.bookbinder.api.xml.XmlPage;
import me.tinyoverflow.bookbinder.example.TreeBook;
import me.tinyoverflow.bookbinder.example.TreeModel.Place;
import me.tinyoverflow.bookbinder.internal.Config;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.gui.screens.Screen;

/** Opens, closes and searches entries that are inside of others. */
public class TreeGameTest implements FabricClientGameTest {
    private ClientGameTestContext context;
    private Driver driver;

    @SuppressWarnings("unchecked")
    private static TreeView<Place> tree(Screen screen) {
        return ((XmlPage) ((TreeBook) screen).getTab().left()).find("tree", TreeView.class).orElseThrow();
    }

    private List<String> names() { return context.computeOnClient(client -> tree(client.gui.screen()).getEntries().stream().map(Place::name).toList()); }

    private void click(String name) {
        driver.click(context.computeOnClient(client -> {
            var tree = tree(client.gui.screen());
            return tree.getEntryArea(tree.getEntries().stream().filter(it -> it.name().equals(name)).findFirst().orElseThrow());
        }));
        context.waitTicks(3);
    }

    @Override
    public void runTest(ClientGameTestContext context) {
        this.context = context;
        driver = new Driver(context);
        try (var game = context.worldBuilder().create()) {
            tree();
        }
    }

    private void tree() {
        driver.window(1920, 1080, 3);
        context.runOnClient(client -> Config.get().setDesign(Design.LIGHT));
        context.setScreen(TreeBook::new);
        context.waitTicks(3);
        check(names().equals(List.of("Overworld", "Nether", "The End", "Spawn")), "Closed: " + names());
        click("Overworld");
        click("Harbor");
        click("The End");
        check(names().equals(List.of("Overworld", "Harbor", "Lighthouse", "Shipyard", "Fish market", "Old town", "Windmill", "Nether", "The End", "Spawn")), "Open: " + names());
        click("Shipyard");
        driver.point(-500, -500);
        context.waitTicks(3);
        context.takeScreenshot("tree");
        context.runOnClient(client -> Config.get().setDesign(Design.DARK));
        context.waitTicks(3);
        context.takeScreenshot("tree-dark");
        context.runOnClient(client -> Config.get().setDesign(Design.LIGHT));
        driver.click(60, 38);
        context.getInput().typeChars("ma");
        context.waitTicks(3);
        context.takeScreenshot("tree-search");
        check(names().equals(List.of("Overworld", "Harbor", "Fish market")), "Found: " + names());
        context.setScreen(() -> null);
    }
}
