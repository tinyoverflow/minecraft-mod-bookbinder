package me.tinyoverflow.bookbinder.api.widget;

/** Where something is if there is more space than it needs. */
public enum Align {
    START, CENTER, END;

    int offset(int room, int size) {
        return switch (this) {
            case START -> 0;
            case CENTER -> (room - size) / 2;
            case END -> room - size;
        };
    }
}
