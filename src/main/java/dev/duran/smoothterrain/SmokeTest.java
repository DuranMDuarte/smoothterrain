package dev.duran.smoothterrain;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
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
        for (int x = -2; x <= 6; x++) {
            for (int z = -2; z <= 2; z++) {
                BlockState stone = Blocks.STONE.defaultBlockState();
                level.setBlockAndUpdate(new BlockPos(x, y - 1, z), stone);
                if (x >= 3) level.setBlockAndUpdate(new BlockPos(x, y, z), stone);
            }
        }
        FakePlayer player = FakePlayerFactory.getMinecraft(level);
        player.setPos(0.5, y, 0.5);
        player.setOnGround(true);
        double highest = y;
        double biggestRise = 0;
        for (int tick = 0; tick < 100 && player.getX() < 4.5; tick++) {
            double before = player.getY();
            player.move(MoverType.SELF, new Vec3(0.05, -0.08, 0));
            biggestRise = Math.max(biggestRise, player.getY() - before);
            highest = Math.max(highest, player.getY());
        }
        boolean passed = Math.abs(highest - (y + 1)) < 0.001 && biggestRise < 0.13;
        System.out.println("SMOKE " + (passed ? "PASS" : "FAIL") + " x=" + player.getX()
                + " height=" + (highest - y) + " biggestRise=" + biggestRise);
        event.getServer().halt(false);
    }
}
