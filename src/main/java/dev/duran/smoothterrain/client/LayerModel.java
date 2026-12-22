package dev.duran.smoothterrain.client;

import dev.duran.smoothterrain.LayerBlock;
import dev.duran.smoothterrain.LayerGeometry;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;

/** The thin steps of one block state: a top per rectangle plus the little walls between heights. */
final class LayerModel implements BakedModel {
    private final TextureAtlasSprite sprite;
    private final List<BakedQuad> quads = new ArrayList<>();

    LayerModel(BlockState state, TextureAtlasSprite sprite, int tint) {
        this.sprite = sprite;
        int nw = state.getValue(LayerBlock.NW), ne = state.getValue(LayerBlock.NE);
        int sw = state.getValue(LayerBlock.SW), se = state.getValue(LayerBlock.SE);
        for (LayerGeometry.Box b : LayerGeometry.boxes(nw, ne, sw, se)) {
            quad(Direction.UP, tint, new int[][] {
                    {b.x0(), b.height(), b.z0()}, {b.x0(), b.height(), b.z1()},
                    {b.x1(), b.height(), b.z1()}, {b.x1(), b.height(), b.z0()}});
        }
        int[][] height = new int[16][16];
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) height[x][z] = LayerGeometry.pixelHeight(nw, ne, sw, se, x, z);
        }
        for (Direction side : Direction.Plane.HORIZONTAL) {
            for (int x = 0; x < 16; x++) {
                for (int z = 0; z < 16; z++) {
                    int nx = x + side.getStepX(), nz = z + side.getStepZ();
                    // At the block edge the wall goes down to the ground; the neighbour covers it if it matches.
                    int below = nx < 0 || nx > 15 || nz < 0 || nz > 15 ? 0 : height[nx][nz];
                    if (height[x][z] > below) wall(side, tint, x, z, below, height[x][z]);
                }
            }
        }
    }

    private void wall(Direction side, int tint, int x, int z, int y0, int y1) {
        // Two ends of the wall, left and right as seen from outside.
        int[] a, b;
        switch (side) {
            case NORTH -> { a = new int[] {x + 1, z}; b = new int[] {x, z}; }
            case SOUTH -> { a = new int[] {x, z + 1}; b = new int[] {x + 1, z + 1}; }
            case WEST -> { a = new int[] {x, z}; b = new int[] {x, z + 1}; }
            default -> { a = new int[] {x + 1, z + 1}; b = new int[] {x + 1, z}; }
        }
        quad(side, tint, new int[][] {{a[0], y1, a[1]}, {a[0], y0, a[1]}, {b[0], y0, b[1]}, {b[0], y1, b[1]}});
    }

    /** Vanilla vertex format: position, colour, texture, light, normal. */
    private void quad(Direction face, int tint, int[][] corners) {
        int[] data = new int[32];
        int normal = (face.getStepX() * 127 & 255) | (face.getStepY() * 127 & 255) << 8
                | (face.getStepZ() * 127 & 255) << 16;
        for (int i = 0; i < 4; i++) {
            float x = corners[i][0] / 16f, y = corners[i][1] / 16f, z = corners[i][2] / 16f;
            float u = face.getAxis() == Direction.Axis.X ? z : x;
            float v = face.getAxis() == Direction.Axis.Y ? z : 1 - y;
            int o = i * 8;
            data[o] = Float.floatToRawIntBits(x);
            data[o + 1] = Float.floatToRawIntBits(y);
            data[o + 2] = Float.floatToRawIntBits(z);
            data[o + 3] = -1;
            data[o + 4] = Float.floatToRawIntBits(sprite.getU(u));
            data[o + 5] = Float.floatToRawIntBits(sprite.getV(v));
            data[o + 7] = normal;
        }
        // Walls are shaded like the top so the steps do not turn into dark stripes.
        quads.add(new BakedQuad(data, tint, face, sprite, false));
    }

    @Override
    public List<BakedQuad> getQuads(BlockState state, Direction side, RandomSource random) {
        return side == null ? quads : List.of();
    }

    @Override public boolean useAmbientOcclusion() { return false; }
    @Override public boolean isGui3d() { return true; }
    @Override public boolean usesBlockLight() { return true; }
    @Override public boolean isCustomRenderer() { return false; }
    @Override public TextureAtlasSprite getParticleIcon() { return sprite; }
    @Override public ItemOverrides getOverrides() { return ItemOverrides.EMPTY; }
}
