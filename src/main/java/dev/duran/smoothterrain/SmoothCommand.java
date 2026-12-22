package dev.duran.smoothterrain;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/** /suavizar [raio em chunks], for terrain that already existed. */
final class SmoothCommand {
    private SmoothCommand() {}

    static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("suavizar")
                .requires(source -> source.hasPermission(2))
                .executes(context -> run(context.getSource(), 4))
                .then(Commands.argument("raio", IntegerArgumentType.integer(0, 8))
                        .executes(context -> run(context.getSource(), IntegerArgumentType.getInteger(context, "raio")))));
    }

    private static int run(CommandSourceStack source, int radius) {
        ServerLevel level = source.getLevel();
        BlockPos center = BlockPos.containing(source.getPosition());
        Smoother smoother = new Smoother(level);
        int placed = 0;
        for (int x = (center.getX() >> 4) - radius; x <= (center.getX() >> 4) + radius; x++) {
            for (int z = (center.getZ() >> 4) - radius; z <= (center.getZ() >> 4) + radius; z++) {
                if (level.hasChunk(x, z)) placed += smoother.smooth(x << 4, z << 4);
            }
        }
        int total = placed;
        source.sendSuccess(() -> Component.literal("Terreno suavizado: " + total + " blocos de camadas."), true);
        return total;
    }
}
