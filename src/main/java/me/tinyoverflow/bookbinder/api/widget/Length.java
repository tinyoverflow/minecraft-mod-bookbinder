package me.tinyoverflow.bookbinder.api.widget;

/** How wide or high a widget in a {@link Row} or {@link Column} is. */
public final class Length {
    enum Kind { CONTENT, FIXED, SHARE, FILL }

    /** As much as the widget needs. */
    public static final Length CONTENT = new Length(Kind.CONTENT, 0, 1);
    /** What all others leave over, also those that come later. Several share it evenly. */
    public static final Length FILL = fill(1);

    final Kind kind;
    /** Pixels, or the weight, or the upper part of the fraction. */
    final int amount;
    final int of;

    private Length(Kind kind, int amount, int of) {
        this.kind = kind;
        this.amount = amount;
        this.of = of;
    }

    /** In pixels of the book. */
    public static Length fixed(int pixels) {
        if (pixels < 0) throw new IllegalArgumentException("Negative length: " + pixels);
        return new Length(Kind.FIXED, pixels, 1);
    }

    /** A part of the whole space without the gaps, {@code share(2, 3)} for two thirds. */
    public static Length share(int part, int of) {
        if (part < 0 || of < 1 || part > of) throw new IllegalArgumentException("Impossible share: " + part + "/" + of);
        return new Length(Kind.SHARE, part, of);
    }

    /** Like {@link #FILL}, but with {@code fill(2)} it gets twice as much as one with {@code fill(1)}. */
    public static Length fill(int weight) {
        if (weight < 1) throw new IllegalArgumentException("Impossible weight: " + weight);
        return new Length(Kind.FILL, weight, 1);
    }

    /** {@code Auto} for the content, {@code 60} for pixels, {@code 2/3} for a share, {@code *} or {@code 2*} for the rest. */
    public static Length parse(String text) {
        String value = text.strip();
        try {
            if (value.equalsIgnoreCase("Auto")) return CONTENT;
            if (value.equals("*")) return FILL;
            if (value.endsWith("*")) return fill(Integer.parseInt(value.substring(0, value.length() - 1).strip()));
            int slash = value.indexOf('/');
            if (slash > 0) return share(Integer.parseInt(value.substring(0, slash).strip()), Integer.parseInt(value.substring(slash + 1).strip()));
            return fixed(Integer.parseInt(value));
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("\"" + text + "\" is not a length. Use Auto, a number like 60, a share like 2/3, or * for the rest");
        }
    }

    /** Without anything to fill or to share, only the content and fixed sizes matter. */
    int wanted(int content) {
        return kind == Kind.FIXED ? amount : content;
    }

    /** The size across the direction of a container. */
    int across(int content, int room) {
        return switch (kind) {
            case CONTENT -> Math.min(content, room);
            case FIXED -> amount;
            case SHARE -> Math.round((float) room * amount / of);
            case FILL -> room;
        };
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof Length length && length.kind == kind && length.amount == amount && length.of == of;
    }

    @Override
    public int hashCode() {
        return (kind.hashCode() * 31 + amount) * 31 + of;
    }

    @Override
    public String toString() {
        return switch (kind) {
            case CONTENT -> "Auto";
            case FIXED -> String.valueOf(amount);
            case SHARE -> amount + "/" + of;
            case FILL -> amount == 1 ? "*" : amount + "*";
        };
    }
}
