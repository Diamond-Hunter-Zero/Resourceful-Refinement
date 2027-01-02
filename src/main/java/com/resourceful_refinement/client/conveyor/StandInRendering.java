package com.resourceful_refinement.client.conveyor;

import com.mojang.blaze3d.vertex.PoseStack;
import com.resourceful_refinement.content.conveyor.StandInBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.ModelBlockRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.ClientHooks;

/** Draws the block that a {@link StandInBlockEntity} takes the place of. */
final class StandInRendering {
    private StandInRendering() {}

    static void draw(StandInBlockEntity standIn, Level level, BlockPos pos, float partialTicks, PoseStack pose, MultiBufferSource buffers) {
        Minecraft minecraft = Minecraft.getInstance();
        BlockState state = standIn.keptState();
        if (state.getRenderShape() == RenderShape.MODEL) {
            ModelBlockRenderer.enableCaching();
            ClientHooks.renderPistonMovedBlocks(pos, state, pose, buffers, level, false, OverlayTexture.NO_OVERLAY, minecraft.getBlockRenderer());
            ModelBlockRenderer.clearCache();
        }
        BlockEntity kept = standIn.keptBlockEntity();
        if (kept != null) drawBlockEntity(kept, LevelRenderer.getLightColor(level, pos), partialTicks, pose, buffers);
    }

    private static <T extends BlockEntity> void drawBlockEntity(T blockEntity, int light, float partialTicks, PoseStack pose, MultiBufferSource buffers) {
        var renderer = Minecraft.getInstance().getBlockEntityRenderDispatcher().getRenderer(blockEntity);
        if (renderer != null) renderer.render(blockEntity, partialTicks, pose, buffers, light, OverlayTexture.NO_OVERLAY);
    }
}
