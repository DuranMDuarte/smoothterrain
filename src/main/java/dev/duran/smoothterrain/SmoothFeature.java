package dev.duran.smoothterrain;

import com.mojang.serialization.Codec;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/** Runs once per new chunk, after everything else was generated. */
public class SmoothFeature extends Feature<NoneFeatureConfiguration> {
    public SmoothFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        int minX = context.origin().getX() & ~15;
        int minZ = context.origin().getZ() & ~15;
        return new Smoother(context.level()).smooth(minX, minZ) > 0;
    }
}
