package dev.duran.smoothterrain;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Decides where ramps exist. No block is ever changed: ramps live in the free space. */
public final class Ramps {
    public static final TagKey<Block> TERRAIN = TagKey.create(Registries.BLOCK,
            ResourceLocation.fromNamespaceAndPath(SmoothTerrain.ID, "terrain"));

    public static volatile boolean enabled = true;

    /** Same order as the bits in RampGeometry. */
    private static final int[][] NEIGHBOURS = {
            {0, -1}, {0, 1}, {-1, 0}, {1, 0}, {-1, -1}, {1, -1}, {-1, 1}, {1, 1}};
    private static final VoxelShape[] SHAPES = new VoxelShape[256];

    private Ramps() {}

    /** 0 when there is no ramp at this position. */
    public static int maskAt(BlockGetter level, BlockPos pos) {
        if (!enabled || !isFree(level, pos) || !isTerrain(level, pos.below())) return 0;
        // Needs headroom, otherwise the ramp leads into a ceiling.
        if (!isFree(level, pos.above())) return 0;

        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        int mask = 0;
        for (int i = 0; i < NEIGHBOURS.length; i++) {
            int x = pos.getX() + NEIGHBOURS[i][0];
            int z = pos.getZ() + NEIGHBOURS[i][1];
            if (!isTerrain(level, cursor.set(x, pos.getY(), z))) continue;
            // Only one-block steps: walls and cliffs stay as they are.
            if (isFree(level, cursor.set(x, pos.getY() + 1, z))) mask |= 1 << i;
        }
        return RampGeometry.normalize(mask);
    }

    private static boolean isTerrain(BlockGetter level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.is(TERRAIN) && state.isCollisionShapeFullBlock(level, pos);
    }

    /** Air, tall grass, flowers, a single snow layer. Never water or lava. */
    private static boolean isFree(BlockGetter level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (!state.getFluidState().isEmpty()) return false;
        return state.isAir() || state.canBeReplaced() || state.getCollisionShape(level, pos).isEmpty();
    }

    public static VoxelShape shape(int mask) {
        VoxelShape shape = SHAPES[mask];
        if (shape == null) {
            shape = build(mask);
            SHAPES[mask] = shape;
        }
        return shape;
    }

    private static VoxelShape build(int mask) {
        final int n = RampGeometry.PIXELS;
        VoxelShape shape = Shapes.empty();
        for (int pz = 0; pz < n; pz++) {
            int start = 0;
            int current = RampGeometry.columnHeight(mask, 0, pz);
            // Merge neighbouring columns of equal height into one box.
            for (int px = 1; px <= n; px++) {
                int next = px < n ? RampGeometry.columnHeight(mask, px, pz) : -1;
                if (next == current) continue;
                if (current > 0) {
                    shape = Shapes.joinUnoptimized(shape, Shapes.box(
                            (double) start / n, 0, (double) pz / n,
                            (double) px / n, (double) current / n, (double) (pz + 1) / n), BooleanOp.OR);
                }
                start = px;
                current = next;
            }
        }
        return shape.optimize();
    }
}
