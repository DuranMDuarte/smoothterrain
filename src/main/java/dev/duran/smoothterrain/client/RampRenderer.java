package dev.duran.smoothterrain.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.duran.smoothterrain.RampGeometry;
import dev.duran.smoothterrain.Ramps;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.event.AddSectionGeometryEvent;
import net.neoforged.neoforge.client.model.data.ModelData;

/** Draws the smooth ramp surface inside the chunk mesh. */
final class RampRenderer implements AddSectionGeometryEvent.AdditionalSectionRenderer {
    private final BlockPos origin;

    RampRenderer(BlockPos origin) {
        this.origin = origin;
    }

    private record Skin(TextureAtlasSprite sprite, float red, float green, float blue, int light) {}

    @Override
    public void render(AddSectionGeometryEvent.SectionRenderingContext context) {
        if (!Ramps.enabled) return;
        BlockAndTintGetter region = context.getRegion();
        PoseStack poseStack = context.getPoseStack();
        for (BlockPos pos : BlockPos.betweenClosed(origin, origin.offset(15, 15, 15))) {
            int mask = Ramps.maskAt(region, pos);
            if (mask == 0) continue;
            Skin skin = skin(region, pos, mask);
            if (skin == null) continue;
            VertexConsumer buffer = context.getOrCreateChunkBuffer(RenderType.solid());
            poseStack.pushPose();
            poseStack.translate(pos.getX() - origin.getX(), pos.getY() - origin.getY(), pos.getZ() - origin.getZ());
            draw(region, pos, mask, skin, buffer, poseStack.last());
            poseStack.popPose();
        }
    }

    /** Takes the top texture and tint of the higher block the ramp leads to. */
    private static Skin skin(BlockAndTintGetter region, BlockPos pos, int mask) {
        int[][] offsets = {{0, -1}, {0, 1}, {-1, 0}, {1, 0}, {-1, -1}, {1, -1}, {-1, 1}, {1, 1}};
        int[] offset = offsets[Integer.numberOfTrailingZeros(mask)];
        BlockPos source = pos.offset(offset[0], 0, offset[1]);
        BlockState state = region.getBlockState(source);
        Minecraft minecraft = Minecraft.getInstance();
        BakedModel model = minecraft.getBlockRenderer().getBlockModel(state);
        List<BakedQuad> quads = model.getQuads(state, Direction.UP, RandomSource.create(42), ModelData.EMPTY, null);
        if (quads.isEmpty()) return null;
        BakedQuad quad = quads.get(0);
        int color = quad.isTinted()
                ? minecraft.getBlockColors().getColor(state, region, source, quad.getTintIndex())
                : 0xFFFFFF;
        return new Skin(quad.getSprite(), (color >> 16 & 255) / 255f, (color >> 8 & 255) / 255f,
                (color & 255) / 255f, LevelRenderer.getLightColor(region, pos));
    }

    private static void draw(BlockAndTintGetter region, BlockPos pos, int mask, Skin skin,
            VertexConsumer buffer, PoseStack.Pose pose) {
        // A single side is a flat plane; corners need a finer grid.
        int cells = Integer.bitCount(mask) == 1 && mask <= RampGeometry.EAST ? 1 : 8;
        float shade = region.getShade(Direction.UP, true);
        for (int i = 0; i < cells; i++) {
            for (int k = 0; k < cells; k++) {
                float x0 = (float) i / cells, x1 = (i + 1f) / cells;
                float z0 = (float) k / cells, z1 = (k + 1f) / cells;
                float[][] corners = {{x0, z0}, {x0, z1}, {x1, z1}, {x1, z0}};
                if (RampGeometry.height(mask, x0, z0) + RampGeometry.height(mask, x0, z1)
                        + RampGeometry.height(mask, x1, z0) + RampGeometry.height(mask, x1, z1) == 0) continue;
                for (float[] c : corners) {
                    // Lifted a hair so the flat part does not flicker against the block below.
                    float y = RampGeometry.height(mask, c[0], c[1]) + 0.001f;
                    vertex(buffer, pose, skin, shade, c[0], y, c[1], c[0], c[1], 0, 1, 0);
                }
            }
        }
        for (Direction side : Direction.Plane.HORIZONTAL) {
            if (region.getBlockState(pos.relative(side)).isSolidRender(region, pos.relative(side))) continue;
            drawSide(region, mask, skin, buffer, pose, side, cells);
        }
    }

    private static void drawSide(BlockAndTintGetter region, int mask, Skin skin, VertexConsumer buffer,
            PoseStack.Pose pose, Direction side, int cells) {
        float shade = region.getShade(side, true);
        for (int i = 0; i < cells; i++) {
            float a = (float) i / cells, b = (i + 1f) / cells;
            // (ax, az) -> (bx, bz) runs left to right as seen from outside.
            float ax, az, bx, bz;
            switch (side) {
                case NORTH -> { ax = 1 - a; az = 0; bx = 1 - b; bz = 0; }
                case SOUTH -> { ax = a; az = 1; bx = b; bz = 1; }
                case WEST -> { ax = 0; az = a; bx = 0; bz = b; }
                default -> { ax = 1; az = 1 - a; bx = 1; bz = 1 - b; }
            }
            float ha = RampGeometry.height(mask, ax, az);
            float hb = RampGeometry.height(mask, bx, bz);
            if (ha == 0 && hb == 0) continue;
            float nx = side.getStepX(), nz = side.getStepZ();
            vertex(buffer, pose, skin, shade, ax, ha, az, a, 1 - ha, nx, 0, nz);
            vertex(buffer, pose, skin, shade, ax, 0, az, a, 1, nx, 0, nz);
            vertex(buffer, pose, skin, shade, bx, 0, bz, b, 1, nx, 0, nz);
            vertex(buffer, pose, skin, shade, bx, hb, bz, b, 1 - hb, nx, 0, nz);
        }
    }

    private static void vertex(VertexConsumer buffer, PoseStack.Pose pose, Skin skin, float shade,
            float x, float y, float z, float u, float v, float nx, float ny, float nz) {
        buffer.addVertex(pose, x, y, z)
                .setColor(skin.red * shade, skin.green * shade, skin.blue * shade, 1f)
                .setUv(skin.sprite.getU(u), skin.sprite.getV(v))
                .setLight(skin.light)
                .setNormal(pose, nx, ny, nz);
    }
}
