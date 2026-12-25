package me.tinyoverflow.bookbinder.api.widget;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import me.tinyoverflow.bookbinder.api.Area;
import me.tinyoverflow.bookbinder.api.Pen;
import org.junit.jupiter.api.Test;

class ColumnTest {
    private final Column column = new Column(new Area(10, 20, 100, 60), 5).setScrolling();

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
        area(0);
        column.getScroll().setOffset(999);
        assertEquals(60, area(2).y());
        column.setWidgets(java.util.List.of(box(20)));
        assertEquals(new Area(10, 20, 100, 20), area(0));
    }

    @Test void partsThatScrollMoveWithTheColumn() {
        var grid = new ItemGrid(new Area(0, 0, 100, 40), index -> {});
        var inner = new Column(new Area(0, 0, 100, 40), 0).setScrolling().add(box(30)).add(box(30));
        column.add(grid).add(inner);
        column.getScroll().setOffset(10);
        assertEquals(area(0), grid.getScroll().getView());
        assertEquals(area(1), inner.getScroll().getView());
        assertEquals(area(1).y(), inner.getChildren().getFirst().getArea().y());
        assertTrue(inner.getScroll().grab(inner.getArea().x() + inner.getArea().w() - 3, inner.getArea().y() + 1), "The bar stayed behind");
    }

    @Test void fillsTheRest() {
        var column = new Column(new Area(0, 0, 100, 100), 4);
        var list = box(10);
        list.setHeight(Length.FILL);
        var extra = box(12);
        boolean[] shown = {false};
        extra.setVisible(() -> shown[0]);
        var footer = box(9);
        column.add(list).add(extra).add(footer);
        column.getChildren();
        assertEquals(87, list.getArea().h());
        assertEquals(new Area(0, 91, 100, 9), footer.getArea());
        shown[0] = true;
        column.getChildren();
        assertEquals(71, list.getArea().h());
        assertEquals(new Area(0, 91, 100, 9), footer.getArea());
    }

    @Test void fillsInAScrollingColumnOnlyAsLongAsEverythingFits() {
        var list = box(10);
        list.setHeight(Length.FILL);
        column.add(list).add(box(20));
        assertEquals(35, area(0).h());
        column.add(box(40));
        assertEquals(10, area(0).h());
        assertEquals(80, column.getScroll().getContent());
    }

    @Test void nestedContainersAsLargeAsTheirContent() {
        var row = new Row(2).add(box(10).setWidth(Length.fixed(30))).add(box(16).setWidth(Length.FILL));
        var inner = new Column(3).add(box(10)).add(box(10));
        column.add(row).add(inner);
        assertEquals(new Area(10, 20, 100, 16), area(0));
        assertEquals(new Area(10, 41, 100, 23), area(1));
        assertEquals(new Area(10, 23, 30, 10), row.getChildren().get(0).getArea());
        assertEquals(new Area(42, 20, 68, 16), row.getChildren().get(1).getArea());
    }

    @Test void surviveWithoutAnySpace() {
        var column = new Column(new Area(0, 0, 0, 0), 4).setScrolling();
        column.add(new Row(4).add(new ItemGrid(index -> {})).add(box(5))).add(new ItemGrid(index -> {}));
        for (var child : column.getChildren()) child.getChildren();
        assertTrue(column.getScroll().getContent() > 0);
    }

    @Test void clicksReachOnlyWhatIsVisible() {
        int[] clicks = {0};
        var button = new BookWidget(new Area(0, 0, 100, 10)) {
            @Override
            public void draw(Pen pen, float delta) {}

            @Override
            public boolean click(double x, double y, boolean doubleClick) {
                clicks[0]++;
                return true;
            }
        };
        column.add(new Row(0).add(button));
        column.click(15, 22, false);
        button.setVisible(() -> false);
        column.click(15, 22, false);
        assertEquals(1, clicks[0]);
    }
}
