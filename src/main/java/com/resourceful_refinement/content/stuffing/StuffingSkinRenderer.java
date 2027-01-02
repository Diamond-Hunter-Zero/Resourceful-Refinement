package com.resourceful_refinement.content.stuffing;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.client.model.data.ModelData;

/**
 * Draws a skin's baked block model, scaled up from the middle of its back face so it stays flush with the pipe.
 * It swells as it fills. The block is {@code ENTITYBLOCK_ANIMATED}, so the chunk mesh doesn't draw it as well.
 */
public class StuffingSkinRenderer implements BlockEntityRenderer<StuffingSkinBlockEntity> {

    /** Create's pipe drain is slightly larger than the skin and reaches inside it. It shows below a scale of about 1.017. */
    private static final float EMPTY_SCALE = 1.02F;
    private static final float FULL_SCALE = 1.12F;

    private final BlockRenderDispatcher blockRenderer;

    public StuffingSkinRenderer(BlockEntityRendererProvider.Context context) {
        this.blockRenderer = context.getBlockRenderDispatcher();
    }

    @Override
    public void render(StuffingSkinBlockEntity be, float partialTick, PoseStack pose, MultiBufferSource buffer,
                       int packedLight, int packedOverlay) {
        Level level = be.getLevel();
        BlockState state = be.getBlockState();
        if (level == null || !(state.getBlock() instanceof StuffingSkinBlock)) {
            return;
        }

        Direction back = StuffingSkinBlock.getPipeFace(state);
        float x = 0.5F + back.getStepX() * 0.5F;
        float y = 0.5F + back.getStepY() * 0.5F;
        float z = 0.5F + back.getStepZ() * 0.5F;
        float scale = Mth.lerp(be.getRenderedFill(partialTick), EMPTY_SCALE, FULL_SCALE);

        pose.pushPose();
        pose.translate(x, y, z);
        pose.scale(scale, scale, scale);
        pose.translate(-x, -y, -z);

        // Tesselated as a block in the level, which keeps the face shading and light of an ordinary block model.
        BakedModel model = blockRenderer.getBlockModel(state);
        blockRenderer.getModelRenderer().tesselateBlock(level, model, state, be.getBlockPos(), pose,
                buffer.getBuffer(RenderType.solid()), false, RandomSource.create(), state.getSeed(be.getBlockPos()),
                packedOverlay, ModelData.EMPTY, RenderType.solid());
        pose.popPose();
    }

    /** A full skin reaches slightly past its own block. */
    @Override
    public AABB getRenderBoundingBox(StuffingSkinBlockEntity be) {
        return new AABB(be.getBlockPos()).inflate(0.125D);
    }
}
