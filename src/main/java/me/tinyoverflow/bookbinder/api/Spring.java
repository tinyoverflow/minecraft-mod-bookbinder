package me.tinyoverflow.bookbinder.api;

/**
 * A value that swings softly to its target. Independent of the frame rate, the target can change at any time.
 * Jumps to the target if the player turned {@link Animations} off.
 */
public final class Spring {
    private static final double FREQUENCY = 22;
    private static final double DAMPING = .7;
    private static final double STEP = .002;

    private double value;
    private double velocity;
    private double target;

    public Spring(double value) {
        this(value, 0);
    }

    /** Starts with a movement, given per second. */
    public Spring(double value, double velocity) {
        this.value = value;
        this.velocity = velocity;
        target = value;
    }

    public double getValue() { return value; }
    public double getVelocity() { return velocity; }
    public double getTarget() { return target; }
    public void setTarget(double target) { this.target = target; }

    /** Goes to the value at once and rests there. */
    public void jumpTo(double value) {
        this.value = value;
        target = value;
        velocity = 0;
    }

    public void step(double seconds) {
        if (!Animations.areEnabled()) {
            jumpTo(target);
            return;
        }
        for (double left = seconds; left > 0; left -= STEP) {
            double h = Math.min(STEP, left);
            velocity += (FREQUENCY * FREQUENCY * (target - value) - 2 * DAMPING * FREQUENCY * velocity) * h;
            value += velocity * h;
        }
        if (Math.abs(target - value) < .003 && Math.abs(velocity) < .08) jumpTo(target);
    }

    public boolean isResting() {
        return value == target && velocity == 0;
    }
}
