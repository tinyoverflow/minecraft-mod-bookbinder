package me.tinyoverflow.bookbinder.internal;

import java.util.HashSet;
import java.util.List;
import java.util.Queue;
import java.util.Set;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.function.LongSupplier;
import me.tinyoverflow.bookbinder.api.BookColor;
import me.tinyoverflow.bookbinder.api.BookSkin;
import me.tinyoverflow.bookbinder.api.BookToast;
import me.tinyoverflow.bookbinder.api.Skins;
import me.tinyoverflow.bookbinder.internal.mixin.BossHealthOverlayAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.toasts.ToastManager;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.util.Util;
import net.minecraft.world.item.ItemStack;

/** Connects the toasts with the game and draws them. Everything except show and close runs on the render thread. */
public final class ToastOverlay {
    private static final ToastOverlay INSTANCE = new ToastOverlay();
    /** Slots of Minecraft's own toasts. */
    private static final int SLOT_HEIGHT = 32;
    private static final int MUSIC_HEIGHT = 30;
    private static final int FIRST_BOSS_BAR = 12;
    private static final int BOSS_BAR_HEIGHT = 19;
    /** Hotbar, hearts, armor and the name of the selected item. */
    private static final int HUD_HEIGHT = 62;
    private static final long LONGEST_FRAME = 250;

    /** What is drawn on a toast. */
    public record Content(BookToast toast, ItemStack item, ToastLayout layout) {}

    /** A toast in the window, for tests. */
    public record Placed(double x, double y, int width, double height) {}

    /** Milliseconds, replaced by tests. */
    public LongSupplier clock = Util::getMillis;

    private final Queue<Runnable> calls = new ConcurrentLinkedQueue<>();
    private final ToastStack<Content> stack = new ToastStack<>();
    private final Set<String> warned = new HashSet<>();
    private ToastPosition position;
    private long lastFrame;
    private int base = ToastPosition.MARGIN;
    private boolean musicShown;
    private boolean inWorld;

    private ToastOverlay() {}

    public static ToastOverlay get() {
        return INSTANCE;
    }

    /** From any thread. The font and the settings are not ready before the game has started. */
    public void show(BookToast toast) {
        calls.add(() -> {
            try {
                add(toast);
            } catch (RuntimeException e) {
                // A mistake in one message must not end the game.
                BookbinderClient.LOGGER.error("The toast from {} cannot be shown", toast.getModId(), e);
            }
        });
    }

    public void close(String modId, String id) {
        calls.add(() -> stack.close(new ToastStack.Key(modId, id)));
    }

    public List<ToastStack.Entry<Content>> visible() {
        return stack.visible();
    }

    /** Reported in every frame that shows the name of the music at the top left. */
    public void showMusic() {
        musicShown = true;
    }

    /** Every frame, even while the HUD is hidden. */
    public void update() {
        var minecraft = Minecraft.getInstance();
        if (!minecraft.isGameLoadFinished()) return;
        // Only what is there now, a mod could add faster than we work.
        for (int left = calls.size(); left > 0; left--) calls.remove().run();
        if (inWorld && minecraft.level == null) stack.leaveWorld();
        inWorld = minecraft.level != null;
    }

    private void add(BookToast toast) {
        var key = toast.getId() == null ? null : new ToastStack.Key(toast.getModId(), toast.getId());
        if (!Config.get().toastsEnabled(toast.getModId())) {
            // Otherwise a toast that stays would never be updated again.
            stack.closeAll(toast.getModId());
            return;
        }
        ItemStack item = toast.getItem();
        boolean icon = toast.getSprite() != null || !item.isEmpty();
        var layout = ToastLayout.of(toast.getTitle().getString(), toast.getText().getString(), icon, toast.getProgress() >= 0, Minecraft.getInstance().font::width);
        var message = new ToastStack.Message<>(toast.getModId(), key, toast.isStaying(), layout.height(), toast.getProgress(), new Content(toast, item, layout));
        if (!stack.show(message) && warned.add(toast.getModId())) {
            BookbinderClient.LOGGER.warn("Too many toasts are waiting, dropping some from {}", toast.getModId());
        }
    }

    public void draw(GuiGraphicsExtractor g, ToastManager manager, int occupiedSlots) {
        long now = clock.getAsLong();
        double seconds = Math.clamp(now - lastFrame, 0, LONGEST_FRAME) / 1000.0;
        lastFrame = now;

        var wanted = Config.get().toastPosition();
        base = base(wanted, occupiedSlots, g.guiHeight());
        musicShown = false;
        if (position != null && position != wanted) stack.restart(base);
        position = wanted;
        stack.step(seconds, Config.get().toastSeconds() * manager.getNotificationDisplayTimeMultiplier(), base, g.guiHeight() - ToastPosition.MARGIN);
        if (stack.visible().isEmpty()) return;

        g.nextStratum();
        // At the bottom they come out from behind the hearts.
        boolean behindHud = position == ToastPosition.BOTTOM;
        if (behindHud) g.enableScissor(0, 0, g.guiWidth(), g.guiHeight() - base + 3);
        // Older toasts are on top, new ones come out from under them.
        for (var entry : stack.visible().reversed()) draw(g, entry);
        if (behindHud) g.disableScissor();
    }

    /** Distance of the first toast to the edge, next to what Minecraft shows there. */
    private int base(ToastPosition position, int occupiedSlots, int screenHeight) {
        return switch (position) {
            case TOP_RIGHT -> occupiedSlots > 0 ? occupiedSlots * SLOT_HEIGHT + ToastStack.GAP : ToastPosition.MARGIN;
            case TOP_LEFT -> musicShown ? MUSIC_HEIGHT + ToastStack.GAP : ToastPosition.MARGIN;
            case TOP -> {
                int bars = ((BossHealthOverlayAccessor) Minecraft.getInstance().gui.hud.getBossOverlay()).bookbinder$events().size();
                // Minecraft stops at a third of the height.
                int fitting = Math.ceilDiv(screenHeight / 3 - FIRST_BOSS_BAR, BOSS_BAR_HEIGHT);
                yield bars > 0 ? FIRST_BOSS_BAR - 4 + Math.min(bars, fitting) * BOSS_BAR_HEIGHT : ToastPosition.MARGIN;
            }
            case BOTTOM -> inWorld ? HUD_HEIGHT : ToastPosition.MARGIN;
            case BOTTOM_LEFT, BOTTOM_RIGHT -> ToastPosition.MARGIN;
        };
    }

    public Placed place(ToastStack.Entry<Content> entry, int screenWidth, int screenHeight) {
        return new Placed(position.x(entry.shown(), screenWidth), position.y(entry.shown(), entry.offset(), entry.height(), screenHeight, base), ToastPosition.WIDTH, entry.height());
    }

    private void draw(GuiGraphicsExtractor g, ToastStack.Entry<Content> entry) {
        var minecraft = Minecraft.getInstance();
        BookSkin skin = Skins.active();
        var colors = skin.getPage();
        Font font = minecraft.font;
        BookToast toast = entry.content().toast();
        ItemStack item = entry.content().item();
        ToastLayout layout = entry.content().layout();
        var place = place(entry, g.guiWidth(), g.guiHeight());
        int height = (int) Math.round(place.height());
        // Whole pixels of the window, finer than the GUI, so it moves smoothly and stays sharp.
        double scale = minecraft.getWindow().getGuiScale();
        g.pose().pushMatrix();
        g.pose().translate((float) (Math.round(place.x() * scale) / scale), (float) (Math.round(place.y() * scale) / scale));
        skin.note(g, 0, 0, ToastPosition.WIDTH, height, entry.number());

        // While the paper still grows, its content must not stick out.
        boolean growing = height < layout.height();
        if (growing) g.enableScissor(1, 1, ToastPosition.WIDTH - 1, Math.max(1, height - 1));
        if (toast.getSprite() != null) g.blitSprite(RenderPipelines.GUI_TEXTURED, toast.getSprite(), 8, 8, 16, 16);
        else if (!item.isEmpty()) g.fakeItem(item, 8, 8);
        int y = ToastLayout.TITLE_Y;
        for (String line : layout.title()) {
            g.text(font, line, layout.textX(), y, colors.heading(), colors.shadow());
            y += ToastLayout.LINE;
        }
        y = layout.textY();
        for (String line : layout.text()) {
            g.text(font, line, layout.textX(), y, colors.text(), colors.shadow());
            y += ToastLayout.LINE;
        }
        if (toast.getProgress() >= 0) {
            int width = ToastPosition.WIDTH - layout.textX() - ToastLayout.PADDING;
            skin.bar(g, layout.textX(), layout.barY(), width, 6, entry.progress(), 0, skin.getColor(toast.getProgress() >= 1 ? BookColor.GREEN : BookColor.GOLD));
        }
        if (growing) g.disableScissor();
        g.pose().popMatrix();
    }
}
