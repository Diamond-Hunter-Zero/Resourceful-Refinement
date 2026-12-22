package com.resourceful_refinement.content.chunk_loader;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** Item form of both chunk loaders: the upright model at rest, textured for the stack's tier. */
public class ChunkLoaderItemRenderer extends BlockEntityWithoutLevelRenderer {

    public static final ChunkLoaderItemRenderer INSTANCE = new ChunkLoaderItemRenderer();

    private ChunkLoaderModel model;

    public ChunkLoaderItemRenderer() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack poseStack,
                             MultiBufferSource bufferSource, int packedLight, int packedOverlay) {
        if (model == null) {
            model = new ChunkLoaderModel(Minecraft.getInstance().getEntityModels().bakeLayer(ChunkLoaderModel.LAYER_LOCATION));
        }
        ChunkLoaderTier tier = stack.getItem() instanceof ChunkLoaderItem item ? item.getTier() : ChunkLoaderTier.BASIC;

        poseStack.pushPose();
        applyDisplayTransform(context, poseStack);
        poseStack.translate(0.5F, 1.5F, 0.5F);
        poseStack.scale(1.0F, -1.0F, -1.0F);
        model.animate(0.0F);
        model.render(poseStack, bufferSource.getBuffer(RenderType.entityCutoutNoCull(tier.texture())),
                packedLight, packedOverlay);
        poseStack.popPose();
    }

    /** Vanilla block-item display transforms, applied by hand since the item model is builtin/entity. */
    private static void applyDisplayTransform(ItemDisplayContext context, PoseStack poseStack) {
        switch (context) {
            case GUI -> {
                poseStack.translate(0.5F, 0.5F, 0.5F);
                poseStack.mulPose(Axis.XP.rotationDegrees(30.0F));
                poseStack.mulPose(Axis.YP.rotationDegrees(225.0F));
                poseStack.scale(0.625F, 0.625F, 0.625F);
                poseStack.translate(-0.5F, -0.5F, -0.5F);
            }
            case GROUND -> {
                poseStack.translate(0.5F, 0.3F, 0.5F);
                poseStack.scale(0.25F, 0.25F, 0.25F);
                poseStack.translate(-0.5F, 0.0F, -0.5F);
            }
            case FIXED -> {
                poseStack.translate(0.5F, 0.5F, 0.5F);
                poseStack.scale(0.5F, 0.5F, 0.5F);
                poseStack.translate(-0.5F, -0.5F, -0.5F);
            }
            case FIRST_PERSON_RIGHT_HAND, FIRST_PERSON_LEFT_HAND -> {
                poseStack.translate(0.5F, 0.4F, 0.5F);
                poseStack.mulPose(Axis.YP.rotationDegrees(45.0F));
                poseStack.scale(0.4F, 0.4F, 0.4F);
                poseStack.translate(-0.5F, -0.5F, -0.5F);
            }
            case THIRD_PERSON_RIGHT_HAND, THIRD_PERSON_LEFT_HAND -> {
                poseStack.translate(0.5F, 0.55F, 0.5F);
                poseStack.mulPose(Axis.XP.rotationDegrees(75.0F));
                poseStack.mulPose(Axis.YP.rotationDegrees(45.0F));
                poseStack.scale(0.375F, 0.375F, 0.375F);
                poseStack.translate(-0.5F, -0.5F, -0.5F);
            }
            default -> {
                poseStack.translate(0.5F, 0.5F, 0.5F);
                poseStack.scale(0.5F, 0.5F, 0.5F);
                poseStack.translate(-0.5F, -0.5F, -0.5F);
            }
        }
    }
}
