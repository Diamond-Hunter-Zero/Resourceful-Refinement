package com.resourceful_refinement.content.chunk_loader;

import com.mojang.blaze3d.vertex.PoseStack;
import com.resourceful_refinement.utilities.ShaftUtilities;
import com.simibubi.create.foundation.blockEntity.renderer.SafeBlockEntityRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;

import static com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer.getAngleForBe;

/**
 * Draws the chunk loader model oriented with its top along FACING, animating while the loader is operational, plus the
 * kinetic half-shaft on its local-bottom input face, turning with the network.
 */
public class ChunkLoaderRenderer extends SafeBlockEntityRenderer<ChunkLoaderBlockEntity> {

    private final ChunkLoaderModel model;

    public ChunkLoaderRenderer(BlockEntityRendererProvider.Context context) {
        this.model = new ChunkLoaderModel(context.bakeLayer(ChunkLoaderModel.LAYER_LOCATION));
    }

    @Override
    protected void renderSafe(ChunkLoaderBlockEntity be, float partialTicks, PoseStack ms, MultiBufferSource buffer,
                              int light, int overlay) {
        float clock = be.getAnimationTicks() + (be.isOperational() ? partialTicks : 0.0F);
        model.animate(clock);
        ms.pushPose();
        orient(ms, be.getFacing());
        model.render(ms, buffer.getBuffer(RenderType.entityCutout(be.getTier().texture())), light, overlay);
        ms.popPose();

        Direction shaftFace = be.getFacing().getOpposite();
        ShaftUtilities.RenderKineticShaft(be.getBlockState(), shaftFace, true,
                getAngleForBe(be, be.getBlockPos(), shaftFace.getAxis()), ms, buffer, light);
    }

    @Override
    public int getViewDistance() {
        return 256;
    }

    /** Maps the model's upright entity-model space onto the block, rotating local up onto {@code facing}. */
    static void orient(PoseStack ms, Direction facing) {
        ms.translate(0.5, 0.5, 0.5);
        ms.mulPose(facing.getRotation());
        ms.translate(0.0, 1.0, 0.0);
        ms.scale(1.0F, -1.0F, -1.0F);
    }
}
