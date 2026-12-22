package dev.duran.smoothterrain;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.registries.DeferredBlock;

/** Places layer blocks on the surface of one area. Used by world generation and by the command. */
public final class Smoother {
    public static final TagKey<Block> TERRAIN = TagKey.create(Registries.BLOCK,
            ResourceLocation.fromNamespaceAndPath(SmoothTerrain.ID, "terrain"));

    private final WorldGenLevel level;
    private final Map<Long, Integer> heights = new HashMap<>();

    public Smoother(WorldGenLevel level) {
        this.level = level;
    }

    /** Smooths the 16x16 area starting at (minX, minZ). Returns how many blocks were placed. */
    public int smooth(int minX, int minZ) {
        int placed = 0;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = minX; x < minX + 16; x++) {
            for (int z = minZ; z < minZ + 16; z++) {
                int y = height(x, z);
                if (y == LayerGeometry.NONE) continue;
                DeferredBlock<LayerBlock> layer = ModContent.layers().get(material(pos.set(x, y, z)));
                if (layer == null || !canHold(pos.set(x, y + 1, z)) || !canHold(pos.set(x, y + 2, z))) continue;
                int nw = LayerGeometry.corner(this::height, x, z, y);
                int ne = LayerGeometry.corner(this::height, x + 1, z, y);
                int sw = LayerGeometry.corner(this::height, x, z + 1, y);
                int se = LayerGeometry.corner(this::height, x + 1, z + 1, y);
                if (nw + ne + sw + se == 0) continue;
                BlockPos above = new BlockPos(x, y + 2, z);
                if (level.getBlockState(above).getBlock() instanceof DoublePlantBlock
                        && level.getBlockState(above).getValue(DoublePlantBlock.HALF) == DoubleBlockHalf.UPPER) {
                    level.setBlock(above, Blocks.AIR.defaultBlockState(), 18);
                }
                level.setBlock(new BlockPos(x, y + 1, z), layer.get().defaultBlockState()
                        .setValue(LayerBlock.NW, nw).setValue(LayerBlock.NE, ne)
                        .setValue(LayerBlock.SW, sw).setValue(LayerBlock.SE, se), 2);
                placed++;
            }
        }
        return placed;
    }

    private Block material(BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.is(Blocks.PODZOL) || state.is(Blocks.MYCELIUM) || state.is(Blocks.COARSE_DIRT)) return Blocks.DIRT;
        if (state.is(BlockTags.BASE_STONE_OVERWORLD)) return Blocks.STONE;
        return state.getBlock();
    }

    /** Air, plants, flowers and thin snow can be replaced by a layer. Never water or lava. */
    private boolean canHold(BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.getFluidState().isEmpty()
                && (state.isAir() || state.canBeReplaced() || state.is(BlockTags.FLOWERS));
    }

    /** Top natural ground of a column, looking through trees and plants but not buildings or water. */
    private int height(int x, int z) {
        return heights.computeIfAbsent((long) x << 32 | (z & 0xFFFFFFFFL), key -> {
            int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
            for (int y = top; y > level.getMinBuildHeight() && y > top - 40; y--) {
                BlockState state = level.getBlockState(pos.set(x, y, z));
                if (state.is(TERRAIN)) return y;
                if (!state.getFluidState().isEmpty()) break;
                boolean passable = state.isAir() || state.canBeReplaced() || state.is(BlockTags.LOGS)
                        || state.is(BlockTags.LEAVES) || state.getBlock() instanceof LayerBlock
                        || state.getCollisionShape(level, pos).isEmpty();
                if (!passable) break;
            }
            return LayerGeometry.NONE;
        });
    }
}
