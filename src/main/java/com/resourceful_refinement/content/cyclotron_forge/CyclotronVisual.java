package com.resourceful_refinement.content.cyclotron_forge;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.resourceful_refinement.content.buildable.BuildableSize;
import com.resourceful_refinement.content.buildable.client.BuildableVisual;
import com.resourceful_refinement.registry.ModBlocks;
import com.resourceful_refinement.registry.ModPartialModels;
import net.createmod.catnip.render.CachedBuffers;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.core.Direction;

/** The parts of an assembled Cyclotron that don't depend on a block entity. */
public final class CyclotronVisual implements BuildableVisual {
    private static final float GLOW_HUE = CyclotronForgeRenderer.getNormalizedHue(0x78ecff);
    /** The brightness of the coils' insides while nothing is being processed. */
    static final float IDLE_GLOW = 0.2f;

    private final CyclotronFrontModel frontCap;
    private final CyclotronBackModel backCap;
    private final CyclotronCoilModel coil;

    public CyclotronVisual(EntityModelSet models) {
        this.frontCap = new CyclotronFrontModel(models.bakeLayer(CyclotronFrontModel.LAYER_LOCATION));
        this.backCap = new CyclotronBackModel(models.bakeLayer(CyclotronBackModel.LAYER_LOCATION));
        this.coil = new CyclotronCoilModel(models.bakeLayer(CyclotronCoilModel.LAYER_LOCATION));
    }

    /** Draws everything but the kinetic shaft. The origin is the corner of the controller block. */
    void drawForge(PoseStack pose, Direction front, int coils, float saturation, float glow, Buffers buffers, int light, int overlay) {
        pose.pushPose();
        pose.translate(0.5, 0.5, 0.5);
        pose.scale(1, -1, -1);
        pose.mulPose(Axis.YP.rotationDegrees(front.toYRot()));

        // Draw one texture at a time. A plain buffer source (Ponder's) shares one builder between
        // render types, so holding several buffers and writing to them in turn mixes up their textures.
        VertexConsumer casing = buffers.get(CyclotronForgeRenderer.TEXTURE);
        frontCap.render(pose, casing, light, overlay);
        pose.pushPose();
        pose.translate(0, 0, coils + 1);
        backCap.render(pose, casing, light, overlay);
        pose.popPose();
        // Odd coils have windows, even coils are plain
        drawCoils(pose, 1, coils, saturation, glow, buffers.get(CyclotronForgeRenderer.COIL_WINDOW_TEXTURE), light, overlay);
        if (coils > 1) drawCoils(pose, 2, coils, saturation, glow, buffers.get(CyclotronForgeRenderer.COIL_TEXTURE), light, overlay);
        pose.popPose();
    }

    private void drawCoils(PoseStack pose, int first, int coils, float saturation, float glow, VertexConsumer buffer, int light, int overlay) {
        for (int i = first; i <= coils; i += 2) {
            pose.pushPose();
            pose.translate(0, 0, i);
            coil.renderWithInteriorTint(pose, buffer, light, overlay, GLOW_HUE, saturation, glow);
            pose.popPose();
        }
    }

    /** The shaft through the middle of the back cap. */
    static void drawShaft(PoseStack pose, Direction front, int coils, float angle, VertexConsumer buffer, int light) {
        Direction back = front.getOpposite();
        pose.pushPose();
        pose.translate(back.getStepX() * (coils + 1), 0, back.getStepZ() * (coils + 1));
        CachedBuffers.partial(front.getAxis() == Direction.Axis.X ? ModPartialModels.SHAFT_X : ModPartialModels.SHAFT_Z, ModBlocks.CYCLOTRON_CONTROLLER.get().defaultBlockState())
                .rotateCentered(angle, front.getAxis()).light(light).renderInto(pose, buffer);
        pose.popPose();
    }

    @Override
    public void draw(PoseStack pose, BuildableSize size, Direction front, Buffers buffers, int light) {
        drawForge(pose, front, size.depth(), 0, IDLE_GLOW, buffers, light, OverlayTexture.NO_OVERLAY);
        drawShaft(pose, front, size.depth(), 0, buffers.get(TextureAtlas.LOCATION_BLOCKS), light);
    }
}
