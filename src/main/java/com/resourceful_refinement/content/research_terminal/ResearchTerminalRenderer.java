package com.resourceful_refinement.content.research_terminal;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.resourceful_refinement.api.research.ResearchIngredient;
import com.resourceful_refinement.utilities.FluidBoxRendering;
import com.simibubi.create.content.logistics.depot.DepotRenderer;
import com.simibubi.create.foundation.blockEntity.renderer.SafeBlockEntityRenderer;
import net.createmod.catnip.animation.AnimationTickHolder;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.world.item.ItemDisplayContext;

public class ResearchTerminalRenderer extends SafeBlockEntityRenderer<ResearchTerminalBlockEntity> {

    private final ResearchTerminalModel model;
    private final ItemRenderer itemRenderer;

    public ResearchTerminalRenderer(BlockEntityRendererProvider.Context context) {
        this.model = new ResearchTerminalModel(context.bakeLayer(ResearchTerminalModel.LAYER_LOCATION));
        this.itemRenderer = context.getItemRenderer();
    }

    @Override
    protected void renderSafe(ResearchTerminalBlockEntity be, float partialTicks, PoseStack pose, MultiBufferSource buffer, int light, int overlay) {
        float time = AnimationTickHolder.getRenderTime(be.getLevel());
        ResearchIngredient cycle = be.getCycle();

        pose.pushPose();
        pose.translate(0.25F, 0.535F, 0.25F);
        pose.scale(0.5F, 0.33F, 0.5F);
        DepotRenderer.renderItemsOf(be, partialTicks, pose, buffer, light, overlay, be.getDepotBehaviour());
        pose.popPose();

        if (cycle != null) renderScanned(be, cycle, time, pose, buffer, light, overlay);

        pose.pushPose();
        pose.translate(0.5, 1.5, 0.5);
        pose.scale(1, -1, -1);
        pose.mulPose(Axis.YP.rotationDegrees(be.getBlockState().getValue(ResearchTerminalBlock.FACING).toYRot()));
        model.animateScan(cycle == null ? 0 : (long) (time * 50));
        model.render(cycle != null, pose, buffer, light, overlay);
        pose.popPose();
    }

    /** Spins what's being researched above the depot. */
    private void renderScanned(ResearchTerminalBlockEntity be, ResearchIngredient cycle, float time, PoseStack pose, MultiBufferSource buffer, int light, int overlay) {
        pose.pushPose();
        pose.translate(0.5F, cycle.isFluid() ? 0.2F : 1.25F, 0.5F);
        pose.mulPose(Axis.YP.rotationDegrees(time % 360));
        if (cycle.isFluid()) {
            FluidBoxRendering.renderFluidStack(be.tank.getFluid(), ResearchTerminalBlockEntity.TANK_CAPACITY, pose, buffer,
                    light, 16.2F / 16.0F, 6F / 16.0F, 3F / 16.0F, true);
        } else {
            pose.scale(0.85F, 0.85F, 0.85F);
            itemRenderer.renderStatic(be.getHeldItem(), ItemDisplayContext.GROUND, light, overlay, pose, buffer, be.getLevel(), (int) be.getBlockPos().asLong());
        }
        pose.popPose();
    }

    @Override
    public int getViewDistance() {
        return 128;
    }
}
