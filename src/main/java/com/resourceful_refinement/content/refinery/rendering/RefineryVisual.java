package com.resourceful_refinement.content.refinery.rendering;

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

/** The parts of an assembled Fluid Refinery that don't depend on a block entity. */
public final class RefineryVisual implements BuildableVisual {
    /** Layers that every refinery has, whatever its size: the base and the top. */
    private static final int FIXED_LAYERS = 2;

    private final RefineryBaseModel base;
    private final RefineryMiddleModel middle;
    private final RefineryTopModel top;
    private final RefineryBlenderModel blender;

    public RefineryVisual(EntityModelSet models) {
        this.base = new RefineryBaseModel(models.bakeLayer(RefineryLayers.BASE));
        this.middle = new RefineryMiddleModel(models.bakeLayer(RefineryLayers.MIDDLE));
        this.top = new RefineryTopModel(models.bakeLayer(RefineryLayers.TOP));
        this.blender = new RefineryBlenderModel(models.bakeLayer(RefineryLayers.BLENDER));
    }

    /** Moves from the corner of the port block to the middle of the base, with the port to the north. */
    static void moveToBase(PoseStack pose, Direction front) {
        pose.translate(0.5, 0, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(-front.toYRot() + 180));
        pose.translate(0, 0, 1);
    }

    /** Switches to the upside-down space that entity models are made in. */
    static void enterModelSpace(PoseStack pose) {
        pose.scale(-1, -1, 1);
        pose.translate(0, -1.5, 0);
    }

    /** @param height total layers, including the base and top */
    void drawCasing(PoseStack pose, int height, VertexConsumer buffer, int light, int overlay) {
        base.render(pose, buffer, light, overlay);
        for (int layer = 1; layer < height; layer++) {
            pose.pushPose();
            pose.translate(0, -layer, 0);
            if (layer < height - 1) middle.render(pose, buffer, light, overlay);
            else top.render(pose, buffer, light, overlay);
            pose.popPose();
        }
    }

    void drawBlenders(PoseStack pose, int height, float degrees, VertexConsumer buffer, int light, int overlay) {
        for (int layer = 1; layer < height - 1; layer++) {
            pose.pushPose();
            pose.translate(0, -layer, 0);
            pose.mulPose(Axis.YP.rotationDegrees(degrees));
            blender.render(pose, buffer, light, overlay);
            pose.popPose();
        }
    }

    static void drawShaft(PoseStack pose, int height, float angle, VertexConsumer buffer, int light) {
        pose.pushPose();
        pose.translate(-0.5, -(height - 1.5), -0.5);
        CachedBuffers.partial(ModPartialModels.SHAFT_VERTICAL, ModBlocks.REFINERY_ACCESS_PORT.get().defaultBlockState())
                .rotateCentered(angle, Direction.Axis.Y).light(light).renderInto(pose, buffer);
        pose.popPose();
    }

    @Override
    public void draw(PoseStack pose, BuildableSize size, Direction front, Buffers buffers, int light) {
        int height = size.height() + FIXED_LAYERS;
        pose.pushPose();
        moveToBase(pose, front);
        enterModelSpace(pose);
        VertexConsumer buffer = buffers.get(FluidRefineryRenderer.TEXTURE);
        drawCasing(pose, height, buffer, light, OverlayTexture.NO_OVERLAY);
        drawBlenders(pose, height, 0, buffer, light, OverlayTexture.NO_OVERLAY);
        drawShaft(pose, height, 0, buffers.get(TextureAtlas.LOCATION_BLOCKS), light);
        pose.popPose();
    }
}
