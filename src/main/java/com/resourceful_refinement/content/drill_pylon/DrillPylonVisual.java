package com.resourceful_refinement.content.drill_pylon;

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

/** The parts of an assembled Drill Pylon that don't depend on a block entity. */
public final class DrillPylonVisual implements BuildableVisual {
    private final DrillPylonModel model;

    public DrillPylonVisual(EntityModelSet models) {
        this.model = new DrillPylonModel(models.bakeLayer(DrillPylonModel.LAYER_LOCATION));
    }

    /** Draws the pylon in the model's current pose. The origin is the corner of the head block. */
    static void drawPylon(DrillPylonModel model, Direction front, PoseStack pose, VertexConsumer buffer, int light, int overlay) {
        pose.pushPose();
        pose.translate(0.5, 0.5, 0.5);
        pose.scale(1, -1, -1);
        // The model's front is authored facing south, so the structure's front maps straight onto its yaw
        pose.mulPose(Axis.YP.rotationDegrees(front.toYRot()));
        model.render(pose, buffer, light, overlay);
        pose.popPose();
    }

    @Override
    public void draw(PoseStack pose, BuildableSize size, Direction front, Buffers buffers, int light) {
        // The end of this animation is the drill at rest
        model.applyAnimation(DrillPylonModel.drill_retract, DrillPylonModel.drill_retract.lengthInSeconds(), 0);
        drawPylon(model, front, pose, buffers.get(DrillPylonRenderer.TEXTURE), light, OverlayTexture.NO_OVERLAY);
        for (Direction side : new Direction[]{front.getClockWise(), front.getCounterClockWise()}) {
            pose.pushPose();
            pose.translate(side.getStepX(), DrillPylonHeadBlockEntity.KINETIC_Y, side.getStepZ());
            ShaftUtilities.RenderKineticShaft(ModBlocks.DRILL_PYLON_KINETIC_PROXY.get().defaultBlockState(), side, true, 0, pose,
                    type -> buffers.get(TextureAtlas.LOCATION_BLOCKS), light);
            pose.popPose();
        }
    }
}
