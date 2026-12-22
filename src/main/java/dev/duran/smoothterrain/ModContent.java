package dev.duran.smoothterrain;

import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModContent {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(SmoothTerrain.ID);
    private static final DeferredRegister<Feature<?>> FEATURES =
            DeferredRegister.create(Registries.FEATURE, SmoothTerrain.ID);

    /** Ground block -> the layer block that matches it. */
    private static final Map<Block, DeferredBlock<LayerBlock>> LAYERS = new LinkedHashMap<>();

    static {
        layer("grass_layer", Blocks.GRASS_BLOCK);
        layer("dirt_layer", Blocks.DIRT);
        layer("sand_layer", Blocks.SAND);
        layer("red_sand_layer", Blocks.RED_SAND);
        layer("gravel_layer", Blocks.GRAVEL);
        layer("stone_layer", Blocks.STONE);
        FEATURES.register("smooth", () -> new SmoothFeature(NoneFeatureConfiguration.CODEC));
    }

    private ModContent() {}

    private static void layer(String name, Block ground) {
        LAYERS.put(ground, BLOCKS.registerBlock(name, LayerBlock::new,
                BlockBehaviour.Properties.ofFullCopy(ground).noOcclusion().noLootTable()));
    }

    public static Map<Block, DeferredBlock<LayerBlock>> layers() {
        return LAYERS;
    }

    static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        FEATURES.register(modBus);
    }
}
