package com.resourceful_refinement.client.conveyor;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.resourceful_refinement.content.conveyor.ConveyorBeltBlock;
import com.resourceful_refinement.content.conveyor.ConveyorBeltBlockEntity;
import com.simibubi.create.AllPartialModels;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;
import com.simibubi.create.content.kinetics.belt.BeltPart;
import com.simibubi.create.content.kinetics.belt.BeltRenderer;
import com.simibubi.create.foundation.blockEntity.renderer.SafeBlockEntityRenderer;
import net.createmod.catnip.animation.AnimationTickHolder;
import net.createmod.catnip.data.Iterate;
import net.createmod.catnip.math.AngleHelper;
import net.createmod.catnip.render.CachedBuffers;
import net.createmod.catnip.render.SpriteShiftEntry;
import net.createmod.catnip.render.SuperByteBuffer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

/** Draws the moving belt and its pulleys, using Create's belt stretched to the full height of the block. The sides are in the block model. */
public class ConveyorBeltRenderer extends SafeBlockEntityRenderer<ConveyorBeltBlockEntity> {
    private static final float STRETCH = 16 / 10f;
    /** The pulley sticks out a little at each end, so that it isn't level with the sides. */
    private static final float PULLEY_SCALE = 1.45f, PULLEY_LENGTH = 1.02f;
    /** How fast the texture moves, as on Create's belts. */
    private static final double SCROLL_SPEED = 1 / 504d, SCROLL_RANGE = 0.5;

    public ConveyorBeltRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    protected void renderSafe(ConveyorBeltBlockEntity belt, float partialTicks, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        BlockState state = belt.getBlockState();
        Direction facing = state.getValue(ConveyorBeltBlock.HORIZONTAL_FACING);
        BeltPart part = state.getValue(ConveyorBeltBlock.PART);
        VertexConsumer buffer = buffers.getBuffer(RenderType.solid());

        // Positive when the texture should move towards the front of the belt
        float speed = belt.getSpeed() * facing.getAxisDirection().getStep() * (facing.getAxis() == Direction.Axis.X ? -1 : 1);
        pose.pushPose();
        pose.translate(0.5, 0.5, 0.5);
        pose.scale(1, STRETCH, 1);
        pose.translate(-0.5, -0.5, -0.5);
        for (boolean bottom : Iterate.trueAndFalse) {
            SuperByteBuffer surface = CachedBuffers.partial(BeltRenderer.getBeltPartial(false, part == BeltPart.START, part == BeltPart.END, bottom), state);
            if (speed != 0) {
                SpriteShiftEntry sprite = BeltRenderer.getSpriteShiftEntry(null, false, bottom);
                double scroll = speed * AnimationTickHolder.getRenderTime(belt.getLevel()) * SCROLL_SPEED + (bottom ? 0.5 : 0);
                float height = sprite.getTarget().getV1() - sprite.getTarget().getV0();
                surface.shiftUVScrolling(sprite, (float) ((scroll - Math.floor(scroll)) * height * SCROLL_RANGE));
            }
            surface.rotateCentered(AngleHelper.rad(AngleHelper.horizontalAngle(facing)), Direction.UP).light(light).renderInto(pose, buffer);
        }
        pose.popPose();

        if (part == BeltPart.MIDDLE) return;
        // The model lies along Y, so turn it to lie across the belt
        SuperByteBuffer pulley = CachedBuffers.partial(AllPartialModels.BELT_PULLEY, state);
        KineticBlockEntityRenderer.standardKineticRotationTransform(pulley, belt, light);
        if (facing.getAxis() == Direction.Axis.Z) pulley.rotateYCenteredDegrees(90);
        pulley.rotateXCenteredDegrees(90).center().scale(PULLEY_SCALE, PULLEY_LENGTH, PULLEY_SCALE).uncenter().renderInto(pose, buffer);
    }
}
