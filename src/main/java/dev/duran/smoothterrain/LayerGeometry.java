package dev.duran.smoothterrain;

import java.util.ArrayList;
import java.util.List;

/**
 * Pure math (no Minecraft classes). A layer block is described by the height of its four
 * corners, in quarters of a block (0..4). The surface is cut into 1-pixel steps.
 */
public final class LayerGeometry {
    /** How far, in blocks, a ramp may stretch over flat ground. */
    public static final int REACH = 4;
    /** Column without usable terrain. */
    public static final int NONE = Integer.MIN_VALUE;

    private LayerGeometry() {}

    /** Terrain height (top solid block) of a column. */
    public interface Heights {
        int at(int x, int z);
    }

    /** A flat rectangle of equal height, all in pixels. */
    public record Box(int x0, int z0, int x1, int z1, int height) {}

    /**
     * Height (0..4) of the lattice corner (cx, cz) for ground at level y. The same corner
     * gives the same value to every block of that level, so neighbours always join.
     */
    public static int corner(Heights heights, int cx, int cz, int y) {
        double toHigher = Double.MAX_VALUE;
        double toLower = Double.MAX_VALUE;
        for (int x = cx - REACH - 1; x <= cx + REACH; x++) {
            for (int z = cz - REACH - 1; z <= cz + REACH; z++) {
                int h = heights.at(x, z);
                if (h == NONE || h == y || h > y + 1) continue; // taller than one block is a wall
                double dx = Math.max(0, Math.max(x - cx, cx - x - 1));
                double dz = Math.max(0, Math.max(z - cz, cz - z - 1));
                double distance = Math.sqrt(dx * dx + dz * dz);
                if (h == y + 1) toHigher = Math.min(toHigher, distance);
                else toLower = Math.min(toLower, distance);
            }
        }
        if (toHigher == 0) return 4;
        if (toLower == 0 || toHigher > REACH) return 0;
        double value = toLower <= REACH ? toLower / (toLower + toHigher) : 1 - toHigher / REACH;
        return (int) Math.round(Math.max(0, value) * 4);
    }

    /** Height in pixels of the 1x1 pixel column (px, pz). North is z = 0, west is x = 0. */
    public static int pixelHeight(int nw, int ne, int sw, int se, int px, int pz) {
        double x = (px + 0.5) / 16, z = (pz + 0.5) / 16;
        double north = nw + (ne - nw) * x;
        double south = sw + (se - sw) * x;
        return (int) Math.round((north + (south - north) * z) * 4);
    }

    /** The surface as few rectangles as a simple greedy merge gives. */
    public static List<Box> boxes(int nw, int ne, int sw, int se) {
        int[][] height = new int[16][16];
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) height[x][z] = pixelHeight(nw, ne, sw, se, x, z);
        }
        boolean[][] used = new boolean[16][16];
        List<Box> boxes = new ArrayList<>();
        for (int z = 0; z < 16; z++) {
            for (int x = 0; x < 16; x++) {
                int h = height[x][z];
                if (used[x][z] || h == 0) continue;
                int x1 = x + 1;
                while (x1 < 16 && !used[x1][z] && height[x1][z] == h) x1++;
                int z1 = z + 1;
                grow:
                while (z1 < 16) {
                    for (int i = x; i < x1; i++) {
                        if (used[i][z1] || height[i][z1] != h) break grow;
                    }
                    z1++;
                }
                for (int i = x; i < x1; i++) {
                    for (int k = z; k < z1; k++) used[i][k] = true;
                }
                boxes.add(new Box(x, z, x1, z1, h));
            }
        }
        return boxes;
    }
}
