package me.tinyoverflow.bookbinder.gametest;

import static me.tinyoverflow.bookbinder.gametest.SkinGameTest.check;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.List;
import me.tinyoverflow.bookbinder.api.Area;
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

    private Area area(String name) {
        return context.computeOnClient(client -> {
            var tree = tree(client.gui.screen());
            return tree.getEntryArea(tree.getEntries().stream().filter(it -> it.name().equals(name)).findFirst().orElseThrow());
        });
    }

    private void click(String name) {
        driver.click(area(name));
        context.waitTicks(3);
    }

    /** Holds an entry above another one, and lets go if there is no name for a picture. */
    private String drag(String name, double x, double y, String picture) {
        context.runOnClient(client -> ((TreeBook) client.gui.screen()).model.moved = null);
        Area from = area(name);
        driver.point(from.getCenterX(), from.getCenterY());
        context.getInput().holdMouse(InputConstants.MOUSE_BUTTON_LEFT);
        context.waitTick();
        driver.point(from.getCenterX() + 6, from.getCenterY());
        driver.point(x, y);
        context.waitTicks(2);
        if (picture != null) context.takeScreenshot(picture);
        context.getInput().releaseMouse(InputConstants.MOUSE_BUTTON_LEFT);
        context.waitTicks(3);
        return context.computeOnClient(client -> {
            var moved = ((TreeBook) client.gui.screen()).model.moved;
            return moved == null ? "nothing" : moved.value().name() + " > " + (moved.target() == null ? "outside" : moved.target().name());
        });
    }

    private String drag(String name, String target) {
        Area to = area(target);
        return drag(name, to.getCenterX(), to.getCenterY(), null);
    }

    private void drag() {
        var before = names();
        Area town = area("Old town");
        String moved = drag("Shipyard", town.getCenterX(), town.getCenterY(), "tree-drag");
        check(moved.equals("Shipyard > Old town"), "Into another: " + moved);
        moved = drag("Harbor", "Nether");
        check(moved.equals("Harbor > Nether"), "With everything inside: " + moved);
        moved = drag("Shipyard", "Windmill");
        check(moved.equals("Shipyard > Overworld"), "Next to another: " + moved);
        for (var it : List.of(List.of("Shipyard", "Lighthouse"), List.of("Overworld", "Harbor"), List.of("Harbor", "Lighthouse"), List.of("Windmill", "Windmill"))) {
            moved = drag(it.getFirst(), it.getLast());
            check(moved.equals("nothing"), it + ": " + moved);
        }
        check(names().equals(before), "Dragging has opened or closed something: " + names());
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
        drag();
        Area view = context.computeOnClient(client -> tree(client.gui.screen()).getArea());
        String moved = drag("Harbor", view.getCenterX(), view.y() - 10, null);
        check(moved.equals("Harbor > outside"), "Above the view: " + moved);
        moved = drag("Shipyard", view.getCenterX(), view.y() + view.h() + 10, "tree-drag-out");
        check(moved.equals("Shipyard > outside"), "Below the view: " + moved);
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
