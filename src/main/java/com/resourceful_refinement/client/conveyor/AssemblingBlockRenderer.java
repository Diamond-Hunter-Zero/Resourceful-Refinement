package com.resourceful_refinement.client.conveyor;

import com.mojang.blaze3d.vertex.PoseStack;
import com.resourceful_refinement.content.block_assembly.AssemblingBlockEntity;
import com.simibubi.create.foundation.blockEntity.renderer.SafeBlockEntityRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;

public class AssemblingBlockRenderer extends SafeBlockEntityRenderer<AssemblingBlockEntity> {
    public AssemblingBlockRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    protected void renderSafe(AssemblingBlockEntity assembling, float partialTicks, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        StandInRendering.draw(assembling, assembling.getLevel(), assembling.getBlockPos(), partialTicks, pose, buffers);
    }
}
