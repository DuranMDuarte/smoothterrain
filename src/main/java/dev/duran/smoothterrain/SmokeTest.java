package dev.duran.smoothterrain;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.server.ServerStartedEvent;

/** Used by the automated build only: walks a fake player up a ramp in a real server. */
final class SmokeTest {
    private SmokeTest() {}

    static void onServerStarted(ServerStartedEvent event) {
        ServerLevel level = event.getServer().overworld();
        int y = 200;
        for (int x = -8; x <= 10; x++) {
            for (int z = -8; z <= 8; z++) {
                BlockState stone = Blocks.STONE.defaultBlockState();
                level.setBlockAndUpdate(new BlockPos(x, y - 1, z), stone);
                if (x >= 3) level.setBlockAndUpdate(new BlockPos(x, y, z), stone);
            }
        }
        new Smoother(level).smooth(0, -16);
        new Smoother(level).smooth(0, 0);
        new Smoother(level).smooth(-16, -16);
        new Smoother(level).smooth(-16, 0);
        FakePlayer player = FakePlayerFactory.getMinecraft(level);
        player.setPos(-3.5, y, 0.5);
        player.setOnGround(true);
        double highest = y;
        double biggestRise = 0;
        for (int tick = 0; tick < 300 && player.getX() < 4.5; tick++) {
            double before = player.getY();
            player.move(MoverType.SELF, new Vec3(0.05, -0.08, 0));
            biggestRise = Math.max(biggestRise, player.getY() - before);
            highest = Math.max(highest, player.getY());
        }
        boolean passed = Math.abs(highest - (y + 1)) < 0.001 && biggestRise < 0.13;
        System.out.println("SMOKE " + (passed ? "PASS" : "FAIL") + " x=" + player.getX()
                + " height=" + (highest - y) + " biggestRise=" + biggestRise);
        int generated = countGeneratedLayers(level);
        System.out.println("SMOKE WORLDGEN " + (generated > 0 ? "PASS" : "FAIL") + " layers=" + generated);
        event.getServer().halt(false);
    }

    /** Generates fresh chunks far from spawn and counts the layer blocks world generation left there. */
    private static int countGeneratedLayers(ServerLevel level) {
        int count = 0;
        for (int cx = 100; cx < 108; cx++) {
            for (int cz = 100; cz < 108; cz++) {
                for (LevelChunkSection section : level.getChunk(cx, cz).getSections()) {
                    for (int i = 0; i < 4096; i++) {
                        if (section.getBlockState(i & 15, i >> 8, i >> 4 & 15).getBlock() instanceof LayerBlock) count++;
                    }
                }
            }
        }
        return count;
    }
}
