package dev.duran.smoothterrain;

import static dev.duran.smoothterrain.RampGeometry.*;
import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class RampGeometryTest {
    @Test
    void eastRampRisesOnePixelAtATime() {
        for (int px = 0; px < 16; px++) assertEquals(px + 1, columnHeight(EAST, px, 7));
    }

    @Test
    void westRampIsMirrored() {
        for (int px = 0; px < 16; px++) assertEquals(16 - px, columnHeight(WEST, px, 7));
    }

    @Test
    void outerCornerOnlyRisesTowardsTheCorner() {
        assertEquals(1, columnHeight(SOUTH_EAST, 0, 0));
        assertEquals(16, columnHeight(SOUTH_EAST, 15, 15));
        assertEquals(0, height(SOUTH_EAST, 1, 0));
    }

    @Test
    void diagonalIsDroppedWhenASideCoversIt() {
        assertEquals(EAST, normalize(EAST | SOUTH_EAST | NORTH_EAST));
    }
}
