package dev.duran.smoothterrain;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class LayerGeometryTest {
    @Test
    void staircaseBecomesOneContinuousSlope() {
        LayerGeometry.Heights stairs = (x, z) -> x;
        assertEquals(0, LayerGeometry.corner(stairs, 0, 0, 0));
        assertEquals(4, LayerGeometry.corner(stairs, 1, 0, 0));
        for (int px = 0; px < 16; px++) assertEquals(px + 1, LayerGeometry.pixelHeight(0, 4, 0, 4, px, 5));
    }

    @Test
    void singleStepSpreadsOverFourBlocks() {
        LayerGeometry.Heights step = (x, z) -> x >= 0 ? 1 : 0;
        for (int d = 0; d <= 4; d++) assertEquals(4 - d, LayerGeometry.corner(step, -d, 0, 0));
    }

    @Test
    void flatGroundAndWallsGetNothing() {
        assertEquals(0, LayerGeometry.corner((x, z) -> 7, 0, 0, 7));
        assertEquals(0, LayerGeometry.corner((x, z) -> x >= 0 ? 5 : 0, 0, 0, 0));
    }
}
