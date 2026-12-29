package me.tinyoverflow.bookbinder.api.settings;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import me.tinyoverflow.bookbinder.api.Area;
import me.tinyoverflow.bookbinder.api.BookIcon;
import me.tinyoverflow.bookbinder.api.BookInfo;
import me.tinyoverflow.bookbinder.api.BookPage;
import me.tinyoverflow.bookbinder.api.ButtonStyle;
import me.tinyoverflow.bookbinder.api.Pen;
import me.tinyoverflow.bookbinder.api.widget.Column;
import me.tinyoverflow.bookbinder.api.widget.Length;
import me.tinyoverflow.bookbinder.api.widget.SettingRow;
import me.tinyoverflow.bookbinder.api.widget.TextButton;
import me.tinyoverflow.bookbinder.internal.Config;
import me.tinyoverflow.bookbinder.internal.TabOrder;
import net.minecraft.network.chat.Component;

/** Order and visibility of the tabs of one book. */
final class TabsPage {
    private final BookInfo book;
    private final Column rows = new Column(4).setScrolling();
    private final BookPage page;

    TabsPage(BookInfo book) {
        this.book = book;
        var reset = new TextButton(Component.translatable("bookbinder.settings.reset"), ButtonStyle.NORMAL, () -> store(TabOrder.NONE))
            .setEnabled(() -> !order().equals(TabOrder.NONE));
        page = BookPage.right(book.getTitle(), new Column(8).add(rows).add(reset.setWidth(Length.FILL)));
        refresh();
    }

    BookPage getPage() { return page; }

    private String id() { return book.getId().toString(); }

    private TabOrder order() { return Config.get().tabOrder(id()); }

    private static String idOf(BookInfo.Tab tab) { return tab.getId().toString(); }

    private void refresh() {
        rows.setWidgets(order().sort(book.getTabs(), TabsPage::idOf).stream().map(TabRow::new).toList());
    }

    private void store(TabOrder order) {
        // Nothing is stored for a book that is as its mod made it.
        boolean usual = order.hidden().isEmpty() && order.sort(book.getTabs(), TabsPage::idOf).equals(book.getTabs());
        Config.get().setTabOrder(id(), usual ? TabOrder.NONE : order);
        refresh();
    }

    private void move(BookInfo.Tab tab, int step) {
        List<String> ids = new ArrayList<>(order().sort(book.getTabs(), TabsPage::idOf).stream().map(TabsPage::idOf).toList());
        int from = ids.indexOf(idOf(tab));
        ids.remove(from);
        ids.add(from + step, idOf(tab));
        store(new TabOrder(ids, order().hidden()));
    }

    private boolean isShown(BookInfo.Tab tab) {
        return order().arrange(book.getTabs(), TabsPage::idOf).contains(tab);
    }

    private boolean isLast(BookInfo.Tab tab) {
        return order().arrange(book.getTabs(), TabsPage::idOf).equals(List.of(tab));
    }

    private void toggle(BookInfo.Tab tab) {
        var hidden = new HashSet<>(order().hidden());
        if (!hidden.remove(idOf(tab))) hidden.add(idOf(tab));
        store(new TabOrder(order().order(), hidden));
    }

    /** A click on the row shows or hides the tab. */
    private final class TabRow extends SettingRow {
        private final BookInfo.Tab tab;

        private TabRow(BookInfo.Tab tab) {
            super(0, 0, HEIGHT, tab.getTitle());
            this.tab = tab;
        }

        private Area button(int fromRight) {
            return new Area(getArea().x() + getArea().w() - fromRight, getArea().y() + 4 + getExtraHeight() / 2, 13, 13);
        }

        private boolean canMove(int step) {
            int index = order().sort(book.getTabs(), TabsPage::idOf).indexOf(tab) + step;
            return index >= 0 && index < book.getTabs().size();
        }

        @Override
        protected int getRightWidth(int width) { return 52; }

        @Override
        public void draw(Pen pen, float delta) {
            drawTitle(pen, 7, 52);
            pen.button(button(49), BookIcon.UP, canMove(-1));
            pen.button(button(34), BookIcon.ARROW, canMove(1));
            boolean on = isShown(tab);
            int color = !isActive(pen) ? pen.getSkin().getPage().muted() : on ? pen.getSkin().getYes() : pen.getSkin().getNo();
            pen.icon(on ? BookIcon.CHECK : BookIcon.CROSS, getArea().x() + getArea().w() - (on ? 15 : 14), getArea().y() + 8 + getExtraHeight() / 2, color);
            if (pen.hovers(button(49)) || pen.hovers(button(34))) pen.setTooltip(List.of(Component.translatable(pen.hovers(button(49)) ? "bookbinder.settings.up" : "bookbinder.settings.down")));
            else if (isLast(tab) && pen.hovers(getArea())) pen.setTooltip(List.of(Component.translatable("bookbinder.settings.last_tab")));
        }

        @Override
        public boolean click(double x, double y, boolean doubleClick) {
            for (int step : new int[] {-1, 1}) {
                if (!button(step < 0 ? 49 : 34).contains(x, y)) continue;
                if (!canMove(step)) return false;
                move(tab, step);
                return true;
            }
            if (isLast(tab)) return false;
            toggle(tab);
            return true;
        }
    }
}
