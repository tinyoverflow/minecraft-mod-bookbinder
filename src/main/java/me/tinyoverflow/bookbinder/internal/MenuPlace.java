package me.tinyoverflow.bookbinder.internal;

import java.util.Comparator;
import java.util.List;
import me.tinyoverflow.bookbinder.api.Area;

/** Finds room for a small button in the menus of the game. Nothing is moved, other mods add buttons there too. */
final class MenuPlace {
    static final int SIZE = 20;
    private static final int GAP = 4;
    /** Buttons as wide as the menu. */
    private static final int WIDE = 200;

    private MenuPlace() {}

    /** Next to one of the wide buttons, beginning at the top, or in the corner at the top right. */
    static Area find(List<Area> taken, int width) {
        var wide = taken.stream().filter(it -> it.w() >= WIDE && it.h() == SIZE).sorted(Comparator.comparingInt(Area::y)).toList();
        for (boolean right : new boolean[] {true, false}) for (Area button : wide) {
            var place = new Area(right ? button.x() + button.w() + GAP : button.x() - GAP - SIZE, button.y(), SIZE, SIZE);
            if (place.x() >= 0 && place.x() + SIZE <= width && taken.stream().noneMatch(it -> touches(it, place))) return place;
        }
        return new Area(width - SIZE - GAP, GAP, SIZE, SIZE);
    }

    private static boolean touches(Area a, Area b) {
        return a.x() < b.x() + b.w() && b.x() < a.x() + a.w() && a.y() < b.y() + b.h() && b.y() < a.y() + a.h();
    }
}
