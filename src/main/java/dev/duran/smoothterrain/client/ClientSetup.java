package dev.duran.smoothterrain.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.duran.smoothterrain.Ramps;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.AddSectionGeometryEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.lwjgl.glfw.GLFW;

public final class ClientSetup {
    private static final KeyMapping TOGGLE = new KeyMapping("key.smoothterrain.toggle",
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_F8, "key.categories.smoothterrain");
    private static boolean wasOnGround;

    private ClientSetup() {}

    public static void init(IEventBus modBus) {
        modBus.addListener((RegisterKeyMappingsEvent event) -> event.register(TOGGLE));
        NeoForge.EVENT_BUS.addListener((AddSectionGeometryEvent event) ->
                event.addRenderer(new RampRenderer(event.getSectionOrigin().immutable())));
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> tick());
    }

    private static void tick() {
        Minecraft minecraft = Minecraft.getInstance();
        while (TOGGLE.consumeClick()) {
            Ramps.enabled = !Ramps.enabled;
            minecraft.levelRenderer.allChanged();
        }
        LocalPlayer player = minecraft.player;
        if (player == null) return;
        stickToSlope(player);
        wasOnGround = player.onGround();
    }

    /** Going downhill, keep the feet on the ramp instead of making tiny falls. */
    private static void stickToSlope(LocalPlayer player) {
        if (!Ramps.enabled || !wasOnGround || player.onGround() || player.getDeltaMovement().y > 0
                || player.getAbilities().flying || player.isPassenger() || player.isInWater()
                || player.isFallFlying() || player.onClimbable()) {
            return;
        }
        BlockPos feet = player.blockPosition();
        if (Ramps.maskAt(player.level(), feet) == 0 && Ramps.maskAt(player.level(), feet.below()) == 0) return;
        double drop = 0.35;
        if (!player.level().noCollision(player, player.getBoundingBox().move(0, -drop, 0))) {
            player.move(MoverType.SELF, new Vec3(0, -drop, 0));
        }
    }
}
