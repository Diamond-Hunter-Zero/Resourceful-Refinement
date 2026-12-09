package com.resourceful_refinement.content.glare.lux;

import com.resourceful_refinement.client.RenderClock;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.resourceful_refinement.ResourcefulRefinementMain;
import com.resourceful_refinement.content.glare.GlareOperationStatus;
import com.resourceful_refinement.registry.ModPartialModels;
import com.simibubi.create.foundation.blockEntity.renderer.SafeBlockEntityRenderer;
import net.createmod.catnip.render.CachedBuffers;
import net.createmod.catnip.render.SuperByteBuffer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.BlockState;

import static com.resourceful_refinement.registry.ModPartialModels.PRISM_ROTATE_DURATION;

public class LuxTransceiverRenderer extends SafeBlockEntityRenderer<LuxTransceiverBlockEntity> {

    public static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(
            ResourcefulRefinementMain.MOD_ID, "textures/block/glare/glare_relay.png");

    private final GlareLuxTransceiverModel model;

    public LuxTransceiverRenderer(BlockEntityRendererProvider.Context context) {
        this.model = new GlareLuxTransceiverModel(context.bakeLayer(GlareLuxTransceiverModel.LAYER_LOCATION));
    }

    @Override
    public int getViewDistance() {
        return 256;
    }

    @Override
    public void renderSafe(LuxTransceiverBlockEntity be, float partialTicks, PoseStack ms, MultiBufferSource buffer,
                           int light, int overlay) {

        BlockState state = be.getBlockState();
        Direction facing = state.getValue(LuxTransceiverBlock.FACING);
        VertexConsumer casingBuffer = buffer.getBuffer(RenderType.entityCutout(TEXTURE));

        ms.pushPose();

        if (facing.getAxis().isVertical())
        {
            boolean isUp = facing == Direction.UP;
            ms.translate(0.5, 0.5, isUp? -0.5 : 1.5);
            ms.scale(1, -1, -1);
            ms.mulPose(Axis.XP.rotationDegrees(isUp? -90 : 90));
        }
        else
        {
            ms.translate(0.5, 1.5, 0.5);
            ms.scale(-1, -1, 1);
            ms.mulPose(Axis.YP.rotationDegrees(facing.getOpposite().toYRot()));
        }


        // --- Render Block Model ---
        float time = RenderClock.time(be.getLevel(), partialTicks);
        float effectiveGameTime = time % (20*PRISM_ROTATE_DURATION);
        model.render(ms, casingBuffer, light, overlay);
        ms.popPose();

        // --- Prism Rendering ---
        SuperByteBuffer prism = CachedBuffers.partialFacing(ModPartialModels.GLARE_PRISM_SMALL, state);

        prism.light(light);
        prism.rotateCentered((float) ((effectiveGameTime/(20*PRISM_ROTATE_DURATION)) * 2f * Math.PI), Direction.Axis.Y);
        prism.rotateCentered((float) ((effectiveGameTime/(20*PRISM_ROTATE_DURATION)) * 2f * Math.PI), Direction.Axis.Z);
        prism.color(be.getGlareOperationStatus() == GlareOperationStatus.OVERLOADED ?  ModPartialModels.PRISM_OFFLINE_COLOUR : ModPartialModels.PRISM_DEFAULT_COLOUR);
        prism.renderInto(ms, buffer.getBuffer(net.minecraft.client.renderer.Sheets.translucentCullBlockSheet()));

    }
}
