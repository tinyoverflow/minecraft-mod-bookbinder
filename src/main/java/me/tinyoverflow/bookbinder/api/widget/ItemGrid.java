package me.tinyoverflow.bookbinder.api.widget;

import java.util.List;
import java.util.function.IntConsumer;
import me.tinyoverflow.bookbinder.api.Area;
import me.tinyoverflow.bookbinder.api.Pen;
import me.tinyoverflow.bookbinder.api.ScrollArea;
import me.tinyoverflow.bookbinder.internal.GridLayout;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** Items in slots. A page fits nine of them next to each other like a chest, with and without a scroll bar. */
public final class ItemGrid extends BookWidget {
    /** What is in a slot. */
    public static final class Slot {
        private final ItemStack stack;
        private final String count;
        private final boolean highlighted;
        private final boolean faded;
        private final List<Component> tooltip;

        private Slot(ItemStack stack, String count, boolean highlighted, boolean faded, List<Component> tooltip) {
            this.stack = stack;
            this.count = count;
            this.highlighted = highlighted;
            this.faded = faded;
            this.tooltip = tooltip;
        }

        /** Empty for an empty slot. */
        public static Slot of(ItemStack stack) {
            return new Slot(stack, null, false, false, null);
        }

        /** Shown instead of the size of the stack, null for the real size. */
        public Slot withCount(String count) { return new Slot(stack, count, highlighted, faded, tooltip); }
        public Slot withHighlight(boolean highlighted) { return new Slot(stack, count, highlighted, faded, tooltip); }
        /** Steps back behind the others, for example because it is not what the player looks for. The amount stays readable. */
        public Slot withFade(boolean faded) { return new Slot(stack, count, highlighted, faded, tooltip); }
        /** Shown instead of the usual one of the item, null for the usual one. */
        public Slot withTooltip(List<Component> tooltip) { return new Slot(stack, count, highlighted, faded, tooltip); }

        private String shownCount() {
            return count != null ? count : stack.getCount() == 1 ? "" : String.valueOf(stack.getCount());
        }
    }

    /** How much of a faded item is covered, 70 %. */
    private static final int FADE = 0xb3;

    private final ScrollArea scroll;
    private final IntConsumer click;
    private List<Slot> slots = List.of();
    private int columns = 9;
    private GridLayout layout;

    public ItemGrid(IntConsumer click) {
        this(new Area(0, 0, 0, 0), click);
        setWidth(Length.FILL);
        setHeight(Length.FILL);
    }

    /** @param view the visible part, the scroll bar is at its right edge
     *  @param click called with the index of the slot */
    public ItemGrid(Area view, IntConsumer click) {
        super(view);
        this.click = click;
        scroll = new ScrollArea(view, view.x() + view.w() - 5).setOverhang(1);
        arrange();
    }

    public void setItems(List<Slot> slots) {
        this.slots = List.copyOf(slots);
        arrange();
    }

    /** Nine if you do not change it. */
    public void setColumns(int columns) {
        this.columns = columns;
        arrange();
    }

    public int getColumns() {
        return layout.columns();
    }

    private void arrange() {
        Area view = scroll.getView();
        layout = GridLayout.of(slots.size(), view.w(), view.h(), columns);
        scroll.setContent(layout.height());
    }

    /** All columns without gaps, and the scroll bar. */
    @Override
    public int getContentWidth() {
        int own = super.getContentWidth();
        return own > 0 ? own : columns * GridLayout.SLOT + GridLayout.BAR;
    }

    @Override
    public int getMinWidth() { return 40; }

    /** All slots, unless it was created with a height. */
    @Override
    public int getContentHeight(int width) {
        int own = super.getContentHeight(width);
        return own > 0 ? own : Math.max(GridLayout.SLOT, GridLayout.of(slots.size(), width, Integer.MAX_VALUE, columns).height());
    }

    @Override
    public int getMinHeight(int width) { return 2 * GridLayout.SLOT; }

    @Override
    public void draw(Pen pen, float delta) {
        Area view = scroll.getView();
        scroll.draw(pen, () -> {
            for (int i = scroll.getOffset() / layout.rowStep() * layout.columns(); i < slots.size(); i++) {
                int y = view.y() + i / layout.columns() * layout.rowStep() - scroll.getOffset();
                if (y > view.y() + view.h()) break;
                drawSlot(pen, slots.get(i), view.x() + layout.left() + i % layout.columns() * layout.columnStep(), y);
            }
        });
    }

    private void drawSlot(Pen pen, Slot slot, int x, int y) {
        var g = pen.getGraphics();
        pen.getSkin().slot(g, x, y, slot.highlighted);
        if (slot.stack.isEmpty()) return;
        g.fakeItem(slot.stack, x + 1, y + 1);
        if (slot.faded) {
            g.fill(x + 1, y + 1, x + 17, y + 17, pen.getSkin().getSlotFill() & 0xffffff | FADE << 24);
            pen.textRight(slot.shownCount(), x + 17, y + 10, pen.getSkin().getSlotMuted());
        } else {
            g.itemDecorations(pen.getFont(), slot.stack, x + 1, y + 1, slot.count);
        }
        if (!pen.hovers(new Area(x, y, GridLayout.SLOT, GridLayout.SLOT))) return;
        g.fill(x + 1, y + 1, x + 17, y + 17, 0x59ffffff);
        pen.setTooltip(slot.tooltip != null ? slot.tooltip : Screen.getTooltipFromItem(Minecraft.getInstance(), slot.stack));
    }

    @Override
    public boolean click(double x, double y, boolean doubleClick) {
        int index = layout.at(x - getArea().x(), y - getArea().y() + scroll.getOffset());
        if (index < 0 || index >= slots.size() || slots.get(index).stack.isEmpty()) return false;
        click.accept(index);
        return true;
    }

    @Override
    public void setArea(Area area) {
        if (area.equals(getArea())) return;
        super.setArea(area);
        scroll.setView(area);
        arrange();
    }

    @Override
    public ScrollArea getScroll() {
        return scroll;
    }
}
