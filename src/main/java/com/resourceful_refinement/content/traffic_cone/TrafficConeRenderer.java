package com.resourceful_refinement.content.traffic_cone;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.resourceful_refinement.registry.ModItems;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** Draws the cone's item model at full size, wobbling when hit. */
public class TrafficConeRenderer extends EntityRenderer<TrafficConeEntity> {
    private static final float WOBBLE_DEGREES = 12;

    private final ItemRenderer itemRenderer;
    private final ItemStack stack = new ItemStack(ModItems.TRAFFIC_CONE.get());

    public TrafficConeRenderer(EntityRendererProvider.Context context) {
        super(context);
        itemRenderer = context.getItemRenderer();
        shadowRadius = 0.4f;
    }

    @Override
    public void render(TrafficConeEntity cone, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(180 - yaw));
        float hurt = cone.hurtTime - partialTick;
        if (hurt > 0) {
            float strength = hurt / cone.hurtDuration;
            pose.mulPose(Axis.XP.rotationDegrees(Mth.sin(strength * Mth.TWO_PI * 1.5f) * strength * WOBBLE_DEGREES));
        }
        pose.translate(0, 0.5, 0); // item models are drawn centred
        itemRenderer.renderStatic(stack, ItemDisplayContext.NONE, light, OverlayTexture.NO_OVERLAY, pose, buffers, cone.level(), cone.getId());
        pose.popPose();
        super.render(cone, yaw, partialTick, pose, buffers, light);
    }

    /** Living entities default to showing their name, so only show one that was given to it. */
    @Override
    protected boolean shouldShowName(TrafficConeEntity cone) {
        return cone.hasCustomName() && super.shouldShowName(cone);
    }

    @Override
    public ResourceLocation getTextureLocation(TrafficConeEntity cone) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
