package dev.duran.smoothterrain;

/**
 * Pure ramp math (no Minecraft classes). A cell is a 1x1 square; the mask says which
 * of its 8 neighbours are one block higher. Coordinates go from 0 to 1.
 */
public final class RampGeometry {
    public static final int NORTH = 1, SOUTH = 2, WEST = 4, EAST = 8;
    public static final int NORTH_WEST = 16, NORTH_EAST = 32, SOUTH_WEST = 64, SOUTH_EAST = 128;
    public static final int PIXELS = 16;

    private RampGeometry() {}

    /** Removes diagonals already covered by a side, so equal shapes share a mask. */
    public static int normalize(int mask) {
        if ((mask & (NORTH | WEST)) != 0) mask &= ~NORTH_WEST;
        if ((mask & (NORTH | EAST)) != 0) mask &= ~NORTH_EAST;
        if ((mask & (SOUTH | WEST)) != 0) mask &= ~SOUTH_WEST;
        if ((mask & (SOUTH | EAST)) != 0) mask &= ~SOUTH_EAST;
        return mask;
    }

    /** Height of the smooth surface at (x, z). North is z = 0, west is x = 0. */
    public static float height(int mask, float x, float z) {
        float h = 0;
        if ((mask & NORTH) != 0) h = Math.max(h, 1 - z);
        if ((mask & SOUTH) != 0) h = Math.max(h, z);
        if ((mask & WEST) != 0) h = Math.max(h, 1 - x);
        if ((mask & EAST) != 0) h = Math.max(h, x);
        if ((mask & NORTH_WEST) != 0) h = Math.max(h, Math.min(1 - x, 1 - z));
        if ((mask & NORTH_EAST) != 0) h = Math.max(h, Math.min(x, 1 - z));
        if ((mask & SOUTH_WEST) != 0) h = Math.max(h, Math.min(1 - x, z));
        if ((mask & SOUTH_EAST) != 0) h = Math.max(h, Math.min(x, z));
        return h;
    }

    /** Height, in pixels, of the collision column (px, pz): 1-pixel stairs. */
    public static int columnHeight(int mask, int px, int pz) {
        float h = 0;
        float low = (float) px / PIXELS, high = (px + 1f) / PIXELS;
        float lowZ = (float) pz / PIXELS, highZ = (pz + 1f) / PIXELS;
        for (float x : new float[] {low, high}) {
            for (float z : new float[] {lowZ, highZ}) {
                h = Math.max(h, height(mask, x, z));
            }
        }
        return Math.round(h * PIXELS);
    }
}
