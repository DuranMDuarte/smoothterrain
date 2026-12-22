package dev.duran.smoothterrain;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.NeoForge;

@Mod(SmoothTerrain.ID)
public class SmoothTerrain {
    public static final String ID = "smoothterrain";

    public SmoothTerrain(IEventBus modBus) {
        ModContent.register(modBus);
        NeoForge.EVENT_BUS.addListener(SmoothCommand::register);
        if (FMLEnvironment.dist.isClient()) {
            dev.duran.smoothterrain.client.ClientSetup.init(modBus);
        }
        if (Boolean.getBoolean("smoothterrain.smoke")) {
            NeoForge.EVENT_BUS.addListener(SmokeTest::onServerStarted);
        }
    }
}
