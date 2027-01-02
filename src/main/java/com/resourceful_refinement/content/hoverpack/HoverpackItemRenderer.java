package com.resourceful_refinement.content.hoverpack;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * Item renderer for the Hoverpack: draws {@link HoverpackWingsModel} in its authored rest pose with the turbines idling.
 * The item JSON parents {@code minecraft:builtin/entity} and carries the display transforms, so by the time
 * {@link #renderByItem} runs the pose stack is in block space (0..1).
 */
public class HoverpackItemRenderer extends BlockEntityWithoutLevelRenderer {

    public static final HoverpackItemRenderer INSTANCE = new HoverpackItemRenderer();

    /** The wings span model Y 4..24px; this centres them vertically in the block. */
    private static final float MODEL_CENTRE_Y = 0.5F + 14.0F / 16.0F;

    /** Matches the worn turbines' idle speed, in radians per tick. */
    private static final float IDLE_SPIN_SPEED = 0.04F;

    private HoverpackWingsModel<LivingEntity> model;

    private HoverpackItemRenderer() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
    }

    /** Bakes lazily: the entity model set is only populated after the first resource reload. */
    private void ensureModel() {
        if (model == null) {
            model = new HoverpackWingsModel<>(Minecraft.getInstance().getEntityModels().bakeLayer(HoverpackWingsModel.LAYER_LOCATION));
        }
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack ms, MultiBufferSource buffer,
                             int light, int overlay) {
        ensureModel();
        Minecraft minecraft = Minecraft.getInstance();
        float time = minecraft.level == null ? 0.0F
                : minecraft.level.getGameTime() + minecraft.getTimer().getGameTimeDeltaPartialTick(true);

        ms.pushPose();
        ms.translate(0.5F, MODEL_CENTRE_Y, 0.5F);
        ms.scale(-1.0F, -1.0F, 1.0F);
        // Show the outer (turbine) side, as the pack is seen from behind its wearer.
        ms.mulPose(Axis.YP.rotationDegrees(180.0F));
        model.setupItemPose((time * IDLE_SPIN_SPEED) % (float) (Math.PI * 2));
        VertexConsumer consumer = ItemRenderer.getFoilBufferDirect(buffer,
                RenderType.entityCutoutNoCull(HoverpackWingsLayer.TEXTURE), true, stack.hasFoil());
        model.renderToBuffer(ms, consumer, light, overlay);
        ms.popPose();
    }
}
