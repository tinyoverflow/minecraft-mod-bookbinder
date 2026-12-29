package me.tinyoverflow.bookbinder.internal.selection;

/** How the ring lies around what is placed. It belongs to the box, so after a quarter turn of the box it is a quarter turn further too. */
final class RingTurn {
    private static final double QUARTER = Math.PI / 2;

    private int turns;
    /** How far it still has to go to where it belongs, clockwise. */
    private double behind;
    /** What stays of it, because the player holds the ring between two steps. */
    private double held;

    /** @param turns quarter turns clockwise at the start */
    RingTurn(int turns) { this.turns = turns; }

    /** The box was turned, and the ring follows on the shorter way. */
    void follow(int turns) {
        int by = Math.floorMod(turns - this.turns, 4);
        behind += (by == 3 ? -1 : by) * QUARTER;
        this.turns = turns;
    }

    /** The ring stays below the mouse. @param angle clockwise from where it belongs, 0 if the player lets go */
    void hold(double angle) { held = -angle; }

    /** Slow enough to see it after a click, but in the hand it has to be right below the mouse. */
    void advance(double seconds, boolean animated) {
        behind = animated ? held + (behind - held) * Math.exp(-seconds * (held == 0 ? 11 : 40)) : held;
    }

    /** Counterclockwise as seen from above, like {@link org.joml.Vector3d#rotateY}. */
    double getAngle() { return behind - turns * QUARTER; }
}
