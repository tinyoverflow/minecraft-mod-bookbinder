package me.tinyoverflow.bookbinder.gametest;

import com.mojang.blaze3d.platform.InputConstants;
import me.tinyoverflow.bookbinder.api.Area;
import me.tinyoverflow.bookbinder.api.BookbinderScreen;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;

/** Uses the mouse and the window like a player. Positions are book coordinates. */
record Driver(ClientGameTestContext context) {
    void point(double x, double y) {
        double[] position = context.computeOnClient(client -> {
            var book = (BookbinderScreen) client.gui.screen();
            int scale = client.getWindow().getGuiScale();
            return new double[] {book.screenX(x) * scale, book.screenY(y) * scale};
        });
        context.getInput().setCursorPos(position[0], position[1]);
        context.waitTick();
    }

    void click(double x, double y) {
        point(x, y);
        context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
        context.waitTick();
    }

    void rightClick(Area area) {
        point(area.getCenterX(), area.getCenterY());
        context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_RIGHT);
        context.waitTick();
    }

    void click(Area area) {
        click(area.getCenterX(), area.getCenterY());
    }

    void window(int width, int height, int guiScale) {
        context.getInput().resizeWindow(width, height);
        context.runOnClient(client -> {
            client.options.guiScale().set(guiScale);
            client.resizeGui();
        });
        context.waitTick();
    }
}
