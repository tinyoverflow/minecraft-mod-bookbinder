package me.tinyoverflow.bookbinder.internal.selection;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

class FittingsTest {
    private static final AABB BOX = new AABB(-9, -9, -9, 9, 9, 9);
    /** This close to the middle, everything in it is 1.25 times as large as the model. */
    private static final double SIZE = 1.25;
    private static final Vec3 BACK_OF_THE_RING = new Vec3(0, 0, 22 / 16.0 * SIZE);
    private static final Handle UP = Handle.ARROWS.stream().filter(it -> it.y() > 0).findFirst().orElseThrow();

    /** Looks at the ring behind the arrow, exactly through the arrow. */
    private static Handle find(Handle before) {
        Vec3 way = BACK_OF_THE_RING.subtract(new Vec3(0, .5625 * SIZE, 0)).normalize();
        return Fittings.find(BOX, new Sight(BACK_OF_THE_RING.subtract(way.scale(6)), way), true, before);
    }

    @Test
    void anArrowComesBeforeTheRing() {
        assertEquals(UP, find(Handle.MIDDLE));
        assertEquals(UP, find(UP));
    }

    @Test
    void theRingIsThereWhileTheArrowsAreNot() {
        assertEquals(Handle.RING, find(null));
        assertEquals(Handle.RING, find(Handle.RING));
    }

    /** The arrow towards the player ends right next to it, and the one that goes down is behind it. */
    @Test
    void theRingComesBeforeWhatIsBehindIt() {
        var eye = new Vec3(0, 6, 9);
        var way = BACK_OF_THE_RING.subtract(eye).normalize();
        assertEquals(Handle.RING, Fittings.find(BOX, new Sight(eye, way), true, Handle.RING));
        for (Handle it : Handle.ARROWS) assertEquals(Handle.RING, Fittings.find(BOX, new Sight(eye, way), true, it));
    }
}
