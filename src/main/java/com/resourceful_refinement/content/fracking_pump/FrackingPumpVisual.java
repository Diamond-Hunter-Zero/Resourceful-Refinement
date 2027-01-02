package com.resourceful_refinement.content.fracking_pump;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.resourceful_refinement.content.buildable.BuildableSize;
import com.resourceful_refinement.content.buildable.client.BuildableVisual;
import com.resourceful_refinement.registry.ModBlocks;
import com.resourceful_refinement.utilities.ShaftUtilities;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.core.Direction;

/** The parts of an assembled Fracking Pylon that don't depend on a block entity. */
public final class FrackingPumpVisual implements BuildableVisual {
    /** The pole starts above the base, and each counterweight ring needs two blocks of it. */
    private static final int BASE_HEIGHT = 3, POLE_PER_RING = 2;

    private final FrackingPumpBaseModel base;
    private final FrackingPumpShaftModel pole;
    private final FrackingPumpTopModel top;
    private final FrackingPumpCounterweightModel counterweight;

    public FrackingPumpVisual(EntityModelSet models) {
        this.base = new FrackingPumpBaseModel(models.bakeLayer(FrackingPumpLayers.BASE));
        this.pole = new FrackingPumpShaftModel(models.bakeLayer(FrackingPumpLayers.SHAFT));
        this.top = new FrackingPumpTopModel(models.bakeLayer(FrackingPumpLayers.TOP));
        this.counterweight = new FrackingPumpCounterweightModel(models.bakeLayer(FrackingPumpLayers.COUNTERWEIGHT));
    }

    /**
     * Draws everything but the kinetic shaft. The origin is the corner of the outlet block.
     *
     * @param pistonMillis how far into their animation the pistons are
     * @param drop         how many blocks the counterweight hangs below the cap
     */
    void drawPylon(PoseStack pose, Direction front, int poleHeight, int rings, long pistonMillis, float drop, VertexConsumer buffer, int light, int overlay) {
        pose.pushPose();
        pose.translate(0.5, 1.5, 0.5);
        pose.scale(1, -1, -1);
        // On pylons facing east or west this points the model backwards. Existing pylons are piped to match, so it has to stay
        pose.mulPose(Axis.YP.rotationDegrees(180 - front.toYRot()));

        base.animatePistons(pistonMillis);
        base.renderToBuffer(pose, buffer, light, overlay, 0xFFFFFFFF);
        // Up is negative from here on
        for (int i = 0; i < poleHeight; i++) {
            pose.pushPose();
            pose.translate(0, -BASE_HEIGHT - i, 0);
            pole.render(pose, buffer, light, overlay);
            pose.popPose();
        }
        pose.translate(0, -BASE_HEIGHT - poleHeight, 0);
        top.render(pose, buffer, light, overlay);
        for (int i = 0; i < rings; i++) {
            pose.pushPose();
            pose.translate(0, drop + i + 1, 0);
            counterweight.render(pose, buffer, light, overlay);
            pose.popPose();
        }
        pose.popPose();
    }

    @Override
    public void draw(PoseStack pose, BuildableSize size, Direction front, Buffers buffers, int light) {
        drawPylon(pose, front, size.height() * POLE_PER_RING, size.height(), 0, 0, buffers.get(FrackingPumpRenderer.TEXTURE), light, OverlayTexture.NO_OVERLAY);
        ShaftUtilities.RenderKineticShaft(ModBlocks.FRACKING_PUMP_OUTLET.get().defaultBlockState(), FrackingPumpOutletBlock.shaftSide(front), true, 0, pose,
                type -> buffers.get(TextureAtlas.LOCATION_BLOCKS), light);
    }
}
