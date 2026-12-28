package me.tinyoverflow.bookbinder.api;

import java.util.List;
import me.tinyoverflow.bookbinder.internal.BookLayout;
import me.tinyoverflow.bookbinder.internal.Stacks;
import me.tinyoverflow.bookbinder.internal.TabOrder;
import me.tinyoverflow.bookbinder.internal.Updates;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** The tabs of an open book as the player has arranged them. If there are too many, arrows turn to the others. */
final class TabStrip {
    private static final Component SETTINGS = Component.translatable("bookbinder.settings");
    private static final Component PREVIOUS = Component.translatable("bookbinder.tabs.previous");
    private static final Component NEXT = Component.translatable("bookbinder.tabs.next");

    private final List<BookTab> all;
    private final List<ItemStack> icons;
    private final ItemStack settingsIcon = Stacks.of(Items.COMPARATOR);
    private List<BookTab> visible;
    private TabSide side = TabSide.LEFT;
    private boolean settings;
    private String mod;
    private int page;

    TabStrip(List<BookTab> all) {
        this.all = all;
        visible = all;
        icons = all.stream().map(it -> it.icon().get()).toList();
    }

    /**
     * @param settings whether there is a tab for the settings at the end
     * @param mod whose book it is, null if nobody knows
     */
    void arrange(TabOrder order, TabSide side, boolean settings, String mod) {
        this.mod = mod;
        visible = order.arrange(all, it -> it.id().toString());
        this.side = side;
        this.settings = settings;
        page = Math.min(page, pages() - 1);
    }

    List<BookTab> getVisible() { return visible; }

    /** The only tab of a book leads nowhere. */
    boolean isNeeded() {
        return settings || visible.size() > 1;
    }

    private int perPage() {
        return BookLayout.tabs(side) - (settings ? 1 : 0);
    }

    private int pages() {
        return Math.max(1, (visible.size() + perPage() - 1) / perPage());
    }

    void reveal(BookTab tab) {
        if (visible.contains(tab)) page = visible.indexOf(tab) / perPage();
    }

    private List<BookTab> shown() {
        if (!isNeeded()) return List.of();
        return visible.subList(page * perPage(), Math.min(visible.size(), (page + 1) * perPage()));
    }

    /** Null if it is not visible at the moment. */
    Area getArea(BookTab tab) {
        int index = shown().indexOf(tab);
        return index < 0 ? null : BookLayout.tab(side, index);
    }

    /** Null without a tab for the settings. */
    Area getSettingsArea() {
        return settings ? BookLayout.lastTab(side) : null;
    }

    private Area previous() {
        return isNeeded() && page > 0 ? BookLayout.previousTabs(side) : null;
    }

    private Area next() {
        return isNeeded() && page < pages() - 1 ? BookLayout.nextTabs(side, perPage()) : null;
    }

    void draw(Pen pen, BookTab open) {
        for (BookTab tab : shown()) draw(pen, getArea(tab), icons.get(all.indexOf(tab)), tab.title(), tab == open);
        if (settings) {
            draw(pen, getSettingsArea(), settingsIcon, SETTINGS, false);
            drawUpdate(pen, Updates.of(mod));
        }
        drawArrow(pen, previous(), side.isHorizontal() ? BookIcon.PREVIOUS : BookIcon.UP, PREVIOUS);
        drawArrow(pen, next(), side.isHorizontal() ? BookIcon.NEXT : BookIcon.ARROW, NEXT);
    }

    private void draw(Pen pen, Area area, ItemStack item, Component title, boolean active) {
        Area drawn = BookLayout.drawnTab(side, area, active);
        Area icon = BookLayout.tabIcon(side, area, active);
        pen.getSkin().tab(pen.getGraphics(), drawn.x(), drawn.y(), side, active);
        pen.getGraphics().fakeItem(item, icon.x(), icon.y());
        if (pen.hovers(area)) pen.setTooltip(List.of(title));
    }

    /** Only a dot, everything else is in the settings. */
    private void drawUpdate(Pen pen, Updates.Update update) {
        if (update == null) return;
        Area icon = BookLayout.tabIcon(side, getSettingsArea(), false);
        int x = icon.x() + icon.w() - 4;
        pen.getGraphics().fill(x - 1, icon.y() - 1, x + 5, icon.y() + 5, 0xff2a1712);
        pen.getGraphics().fill(x, icon.y(), x + 4, icon.y() + 4, 0xfff0c050);
        if (pen.hovers(getSettingsArea())) pen.setTooltip(List.of(SETTINGS, Component.translatable("bookbinder.update.version", update.version())));
    }

    private static void drawArrow(Pen pen, Area area, BookIcon icon, Component title) {
        if (area == null) return;
        pen.button(area, icon, true);
        if (pen.hovers(area)) pen.setTooltip(List.of(title));
    }

    /** What a click did. */
    enum Hit { NOTHING, TURNED, SETTINGS }

    /** The tab that was clicked, or null. */
    BookTab tabAt(double x, double y) {
        for (BookTab tab : shown()) if (getArea(tab).contains(x, y)) return tab;
        return null;
    }

    Hit click(double x, double y) {
        if (settings && getSettingsArea().contains(x, y)) return Hit.SETTINGS;
        for (int step : new int[] {-1, 1}) {
            Area arrow = step < 0 ? previous() : next();
            if (arrow == null || !arrow.contains(x, y)) continue;
            page += step;
            return Hit.TURNED;
        }
        return Hit.NOTHING;
    }
}
