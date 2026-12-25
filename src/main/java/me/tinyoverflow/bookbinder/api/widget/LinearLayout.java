package me.tinyoverflow.bookbinder.api.widget;

import java.util.List;

/** Shares the space of a row or a column between its widgets. */
final class LinearLayout {
    record Part(Length length, int content, int min) {}

    private LinearLayout() {}

    /** @param shrinks whether widgets may become smaller than their content if there is too little space */
    static int[] distribute(List<Part> parts, int room, int gap, boolean shrinks) {
        int[] sizes = new int[parts.size()];
        int free = Math.max(0, room - gap * Math.max(0, parts.size() - 1));
        int rest = free;
        double shares = 0;
        int shared = 0;
        for (int i = 0; i < sizes.length; i++) {
            Part part = parts.get(i);
            switch (part.length.kind) {
                case CONTENT -> sizes[i] = part.content;
                case FIXED -> sizes[i] = part.length.amount;
                case SHARE -> {
                    // Rounds the ends and not the sizes, so three thirds are never one pixel short.
                    shares += (double) part.length.amount / part.length.of;
                    int end = (int) Math.ceil(shares * free - 1e-6);
                    sizes[i] = end - shared;
                    shared = end;
                }
                case FILL -> {}
            }
            rest -= sizes[i];
        }
        fill(parts, sizes, rest);
        if (shrinks) shrink(parts, sizes, free);
        return sizes;
    }

    private static void fill(List<Part> parts, int[] sizes, int rest) {
        boolean[] done = new boolean[sizes.length];
        while (true) {
            int weights = 0;
            for (int i = 0; i < sizes.length; i++) if (isOpen(parts, done, i)) weights += parts.get(i).length.amount;
            if (weights == 0) return;
            // Whoever would get less than its minimum gets that, and the others share what is left.
            boolean tooSmall = false;
            int before = rest;
            for (int i = 0; i < sizes.length; i++) {
                Part part = parts.get(i);
                if (!isOpen(parts, done, i) || (long) Math.max(0, before) * part.length.amount / weights >= part.min) continue;
                sizes[i] = part.min;
                rest -= part.min;
                done[i] = tooSmall = true;
            }
            if (tooSmall) continue;
            int given = 0;
            for (int i = 0; i < sizes.length; i++) {
                if (!isOpen(parts, done, i)) continue;
                sizes[i] = (int) ((long) Math.max(0, rest) * parts.get(i).length.amount / weights);
                given += sizes[i];
            }
            for (int i = 0; given < rest; i = (i + 1) % sizes.length) {
                if (!isOpen(parts, done, i)) continue;
                sizes[i]++;
                given++;
            }
            return;
        }
    }

    private static boolean isOpen(List<Part> parts, boolean[] done, int index) {
        return parts.get(index).length.kind == Length.Kind.FILL && !done[index];
    }

    private static void shrink(List<Part> parts, int[] sizes, int free) {
        int over = -free;
        for (int size : sizes) over += size;
        for (int i = 0; i < sizes.length && over > 0; i++) {
            Part part = parts.get(i);
            if (part.length.kind != Length.Kind.CONTENT) continue;
            int less = Math.clamp(sizes[i] - part.min, 0, over);
            sizes[i] -= less;
            over -= less;
        }
    }
}
