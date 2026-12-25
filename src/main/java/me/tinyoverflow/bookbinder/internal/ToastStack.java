package me.tinyoverflow.bookbinder.internal;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import me.tinyoverflow.bookbinder.api.Animations;
import me.tinyoverflow.bookbinder.api.Spring;

/** Order, timing and movement of the toasts, without Minecraft. Not thread-safe. */
public final class ToastStack<T> {
    static final int GAP = 3;
    private static final int MAX_VISIBLE = 3;
    /** Of each mod, so one cannot use up the places of the others. */
    private static final int MAX_WAITING = 20;
    /** Seconds between two new toasts. */
    private static final double STAGGER = .15;
    private static final double PROGRESS_TIME = .25;

    /** Identifies a toast of one mod, so it can be updated. */
    record Key(String mod, String id) {}

    /** {@code key} may be null. A negative {@code progress} means there is no bar. */
    record Message<T>(String mod, Key key, boolean stays, int height, double progress, T content) {}

    public static final class Entry<T> {
        private final int number;
        private Message<T> message;
        private double age;
        private final Spring shown = new Spring(0);
        private Spring offset;
        private final Spring height;
        private double progressFrom;
        private double progressTime = PROGRESS_TIME;

        private Entry(Message<T> message, int number) {
            this.message = message;
            this.number = number;
            height = new Spring(message.height());
            shown.setTarget(1);
        }

        private boolean isLeaving() { return shown.getTarget() == 0; }

        private void update(Message<T> message, boolean waiting) {
            double before = progress();
            boolean moves = !waiting && before >= 0 && message.progress() >= 0 && message.progress() != this.message.progress();
            if (moves) {
                progressFrom = before;
                progressTime = 0;
            } else if (message.progress() != this.message.progress()) {
                progressTime = PROGRESS_TIME;
            }
            this.message = message;
            age = 0;
            shown.setTarget(1);
            if (waiting) height.jumpTo(message.height());
            else height.setTarget(message.height());
        }

        public T content() { return message.content(); }
        /** From 0, outside of the window, to 1, slightly beyond while swinging. */
        public double shown() { return shown.getValue(); }
        /** Distance to the edge of the window. */
        public double offset() { return offset.getValue(); }
        public double height() { return height.getValue(); }
        /** Consecutive number, selects the look of the paper. */
        public int number() { return number; }

        /** The bar as it is drawn right now, negative without a bar. */
        public double progress() {
            double target = message.progress();
            double t = progressTime / PROGRESS_TIME;
            return t >= 1 || !Animations.areEnabled() ? target : progressFrom + (target - progressFrom) * t * (2 - t);
        }
    }

    private final List<Entry<T>> visible = new ArrayList<>();
    private final List<Entry<T>> waiting = new ArrayList<>();
    private double sinceLast = STAGGER;
    private int count;

    /** The oldest toast comes first. */
    List<Entry<T>> visible() { return Collections.unmodifiableList(visible); }
    int waiting() { return waiting.size(); }

    /** Updates the toast with the same key or adds a new one. Returns false if too many of this mod are waiting. */
    boolean show(Message<T> message) {
        if (message.key() != null) {
            for (var entry : visible) {
                if (message.key().equals(entry.message.key())) {
                    entry.update(message, false);
                    return true;
                }
            }
            for (var entry : waiting) {
                if (message.key().equals(entry.message.key())) {
                    entry.update(message, true);
                    return true;
                }
            }
        }
        if (waiting.stream().filter(it -> it.message.mod().equals(message.mod())).count() >= MAX_WAITING) return false;
        waiting.add(new Entry<>(message, count++));
        return true;
    }

    void close(Key key) {
        waiting.removeIf(it -> key.equals(it.message.key()));
        for (var entry : visible) if (key.equals(entry.message.key())) entry.shown.setTarget(0);
    }

    /** When the player turned the mod off. */
    void closeAll(String mod) {
        waiting.removeIf(it -> mod.equals(it.message.mod()));
        for (var entry : visible) if (mod.equals(entry.message.mod())) entry.shown.setTarget(0);
    }

    /** Nobody updates the toasts that stay any more. */
    void leaveWorld() {
        waiting.removeIf(it -> it.message.stays());
        for (var entry : visible) if (entry.message.stays()) entry.shown.setTarget(0);
    }

    /** Slides everything in again, for example at another edge. */
    void restart(int base) {
        visible.removeIf(Entry::isLeaving);
        double offset = base;
        for (var entry : visible) {
            entry.shown.jumpTo(0);
            entry.shown.setTarget(1);
            entry.offset.jumpTo(offset);
            entry.height.jumpTo(entry.message.height());
            offset += entry.message.height() + GAP;
        }
    }

    /** {@code base} is the distance of the first toast to the edge, {@code room} that of the farthest end of the last one. */
    void step(double seconds, double duration, int base, int room) {
        sinceLast += seconds;
        visible.removeIf(it -> it.isLeaving() && it.shown() <= 0);
        var entry = visible.size() < MAX_VISIBLE && sinceLast >= STAGGER ? next(base, room) : null;
        if (entry != null) {
            waiting.remove(entry);
            if (visible.isEmpty()) {
                entry.offset = new Spring(base);
            } else {
                var last = visible.getLast();
                entry.offset = new Spring(last.offset() + last.height() + GAP, last.offset.getVelocity());
            }
            visible.add(entry);
            sinceLast = 0;
        }
        double offset = base;
        for (var it : visible) {
            // The time to read starts when the toast has arrived.
            if (!it.isLeaving() && !it.message.stays() && it.shown() > .98) {
                it.age += seconds;
                if (it.age >= duration) it.shown.setTarget(0);
            }
            it.shown.step(seconds);
            it.offset.setTarget(offset);
            it.offset.step(seconds);
            it.height.step(seconds);
            it.progressTime = Math.min(PROGRESS_TIME, it.progressTime + seconds);
            offset += it.message.height() + GAP;
        }
    }

    /** The first one waits until it fits. Only next to toasts that stay others may pass, that could take forever. */
    private Entry<T> next(int base, int room) {
        boolean pass = visible.stream().allMatch(it -> it.message.stays());
        for (var entry : waiting) {
            if (fits(entry, base, room)) return entry;
            if (!pass) return null;
        }
        return null;
    }

    private boolean fits(Entry<T> next, int base, int room) {
        if (visible.isEmpty()) return true;
        int end = base + next.message.height();
        for (var entry : visible) end += entry.message.height() + GAP;
        return end <= room;
    }
}
