package com.resourceful_refinement.content.fracking_pump;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.resourceful_refinement.ResourcefulRefinementMain;
import com.resourceful_refinement.content.forge_mould.*;
import com.resourceful_refinement.utilities.ShaftUtilities;
import com.simibubi.create.foundation.blockEntity.renderer.SafeBlockEntityRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.BlockState;

import static com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer.getAngleForBe;

public class FrackingPumpRenderer extends SafeBlockEntityRenderer<FrackingPumpOutletBlockEntity> {

    public static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(ResourcefulRefinementMain.MOD_ID, "textures/block/fracking_pump.png");

    private final FrackingPumpOutletModel outletModel;
    private final FrackingPumpVisual visual;

    private long ponderTimer = 0;

    public FrackingPumpRenderer(BlockEntityRendererProvider.Context context) {
        this.outletModel = new FrackingPumpOutletModel(context.bakeLayer(FrackingPumpLayers.OUTLET));
        this.visual = new FrackingPumpVisual(context.getModelSet());
    }



    @Override
    protected void renderSafe(FrackingPumpOutletBlockEntity be, float partialTicks, PoseStack ms, MultiBufferSource buffer, int light, int overlay) {
        BlockState state = be.getBlockState();
        Direction facing = state.getValue(FrackingPumpOutletBlock.FACING);

        VertexConsumer vc = buffer.getBuffer(RenderType.entityCutout(TEXTURE));

        if (!be.isAssembled() && be.renderFalsePylon <= 0) {
            ms.pushPose();
            ms.translate(0.5, 1.5, 0.5);
            ms.scale(1.0F, -1.0F, -1.0F);
            ms.mulPose(com.mojang.math.Axis.YP.rotationDegrees(180 - facing.toYRot()));
            outletModel.render(ms, vc, light, overlay);
            ms.popPose();
            
            // --- Shaft Kinetic Rendering (when disassembled) ---
            renderKineticShaft(be, state, ms, buffer, light);
            return;
        }

        // --- Assembled Multiblock Rendering ---
        long time = be.getLevel().getGameTime();
        int rpmThreshold = be.getRequiredRPM();

        int poleHeight = be.getPoleHeight();
        if (be.renderFalsePylon > 0)
            poleHeight = be.renderFalsePylon;
        int ringHeight = be.getRingHeight();
        if (be.renderFalsePylon > 0)
            ringHeight = be.renderFalsePylon/2;


        long timeMs = 0;
        if (Math.abs(be.getSpeed()) >= rpmThreshold) {
            timeMs = (long) ((time + partialTicks) * 50);
            if (be.renderFalsePylon > 0)
            {
                ponderTimer += 1;
                timeMs = ponderTimer * 20;
            }
        }

        // Counterweight
        float dropProgress = 0;
        if (Math.abs(be.getSpeed()) >= rpmThreshold) {
            float tickProgress = (time % FrackingPumpOutletBlockEntity.DROP_CYCLE_DURATION) + partialTicks;
            if (be.renderFalsePylon > 0)
                tickProgress = (ponderTimer * 0.5f) % (int)FrackingPumpOutletBlockEntity.DROP_CYCLE_DURATION;

            float normalized = tickProgress / FrackingPumpOutletBlockEntity.DROP_CYCLE_DURATION;
            // Cycle: rapid drop (0 to 0.1), slow rise (0.1 to 1.0)
            if (normalized < FrackingPumpOutletBlockEntity.DROP_NORMALISED_DURATION) {
                dropProgress = normalized / FrackingPumpOutletBlockEntity.DROP_NORMALISED_DURATION;
            } else if (normalized < FrackingPumpOutletBlockEntity.DROP_NORMALISED_DURATION + FrackingPumpOutletBlockEntity.DROP_PAUSE_NORMALISED_DURATION) {
                dropProgress = 1;
            } else {
                dropProgress = 1.0f - ((normalized - FrackingPumpOutletBlockEntity.DROP_NORMALISED_DURATION - FrackingPumpOutletBlockEntity.DROP_PAUSE_NORMALISED_DURATION) / (1 - FrackingPumpOutletBlockEntity.DROP_NORMALISED_DURATION - FrackingPumpOutletBlockEntity.DROP_PAUSE_NORMALISED_DURATION));
            }
        }
        
        float dropDistance = poleHeight - ringHeight; // It can drop until it hits the casing
        if (dropDistance < 0) dropDistance = 0;
        
        float counterweightYOffset = dropProgress * dropDistance;

        visual.drawPylon(ms, facing, poleHeight, ringHeight, timeMs, counterweightYOffset, vc, light, overlay);

        // --- Shaft Kinetic Rendering (when assembled) ---
        renderKineticShaft(be, state, ms, buffer, light);
    }

    private void renderKineticShaft(FrackingPumpOutletBlockEntity be, BlockState state, PoseStack ms, MultiBufferSource buffer, int light) {

        Direction shaftFace = FrackingPumpOutletBlock.shaftSide(state.getValue(FrackingPumpOutletBlock.FACING));
        Direction.Axis shaftAxis = shaftFace.getAxis();

        ShaftUtilities.RenderKineticShaft(
                state,
                shaftFace,
                true,
                getAngleForBe(be, be.getBlockPos(), shaftAxis),
                ms, buffer, light);
    }

    @Override
    public int getViewDistance() {
        return 256;
    }
}
