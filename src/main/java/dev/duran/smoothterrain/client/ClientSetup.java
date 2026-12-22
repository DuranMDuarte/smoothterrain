package dev.duran.smoothterrain.client;

import dev.duran.smoothterrain.LayerBlock;
import dev.duran.smoothterrain.ModContent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.client.renderer.block.BlockModelShaper;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.Material;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.GrassColor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.common.NeoForge;

public final class ClientSetup {
    private static boolean wasOnGround;

    private ClientSetup() {}

    public static void init(IEventBus modBus) {
        modBus.addListener(ClientSetup::models);
        modBus.addListener(ClientSetup::colors);
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> tick());
    }

    private static void models(ModelEvent.ModifyBakingResult event) {
        ModContent.layers().forEach((ground, layer) -> {
            String name = ground == Blocks.GRASS_BLOCK ? "grass_block_top"
                    : net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(ground).getPath();
            TextureAtlasSprite sprite = event.getTextureGetter().apply(new Material(InventoryMenu.BLOCK_ATLAS,
                    ResourceLocation.withDefaultNamespace("block/" + name)));
            int tint = ground == Blocks.GRASS_BLOCK ? 0 : -1;
            for (BlockState state : layer.get().getStateDefinition().getPossibleStates()) {
                event.getModels().put(BlockModelShaper.stateToModelLocation(state), new LayerModel(state, sprite, tint));
            }
        });
    }

    private static void colors(RegisterColorHandlersEvent.Block event) {
        event.register((state, level, pos, tintIndex) -> level != null && pos != null
                        ? BiomeColors.getAverageGrassColor(level, pos) : GrassColor.getDefaultColor(),
                ModContent.layers().get(Blocks.GRASS_BLOCK).get());
    }

    private static void tick() {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) return;
        stickToSlope(player);
        wasOnGround = player.onGround();
    }

    /** Going downhill, keep the feet on the layers instead of making tiny falls. */
    private static void stickToSlope(LocalPlayer player) {
        if (!wasOnGround || player.onGround() || player.getDeltaMovement().y > 0
                || player.getAbilities().flying || player.isPassenger() || player.isInWater()
                || player.isFallFlying() || player.onClimbable()) {
            return;
        }
        BlockPos feet = player.blockPosition();
        if (!(player.level().getBlockState(feet).getBlock() instanceof LayerBlock)
                && !(player.level().getBlockState(feet.below()).getBlock() instanceof LayerBlock)) {
            return;
        }
        double drop = 0.35;
        if (!player.level().noCollision(player, player.getBoundingBox().move(0, -drop, 0))) {
            player.move(MoverType.SELF, new Vec3(0, -drop, 0));
        }
    }
}
