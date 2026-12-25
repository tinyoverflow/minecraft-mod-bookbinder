package me.tinyoverflow.bookbinder.api.widget;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import me.tinyoverflow.bookbinder.api.Area;
import me.tinyoverflow.bookbinder.api.Pen;
import org.junit.jupiter.api.Test;

class WidgetColumnTest {
    private final WidgetColumn column = new WidgetColumn(new Area(10, 20, 100, 60), 5);

    private static BookWidget box(int height) {
        return new BookWidget(new Area(0, 0, 100, height)) {
            @Override
            public void draw(Pen pen, float delta) {}
        };
    }

    private Area area(int index) {
        return column.getChildren().get(index).getArea();
    }

    @Test void arrangesBelowEachOther() {
        column.add(box(20)).add(box(30));
        assertEquals(new Area(10, 20, 100, 20), area(0));
        assertEquals(new Area(10, 45, 100, 30), area(1));
    }

    @Test void makesRoomForTheScrollBar() {
        column.add(box(20)).add(box(30)).add(box(20));
        assertEquals(91, area(0).w());
        column.getScroll().setOffset(999);
        assertEquals(60, area(2).y());
        column.clear();
        column.add(box(20));
        assertEquals(new Area(10, 20, 100, 20), area(0));
    }

    @Test void partsThatScrollMoveWithTheColumn() {
        var grid = new ItemGrid(new Area(0, 0, 100, 40), index -> {});
        var inner = new WidgetColumn(new Area(0, 0, 100, 40), 0).add(box(30)).add(box(30));
        column.add(grid).add(inner);
        column.getScroll().setOffset(10);
        assertEquals(area(0), grid.getScroll().getView());
        assertEquals(area(1), inner.getScroll().getView());
        assertEquals(area(1).y(), inner.getChildren().getFirst().getArea().y());
        assertTrue(inner.getScroll().grab(inner.getArea().x() + inner.getArea().w() - 3, inner.getArea().y() + 1), "The bar stayed behind");
    }
}
