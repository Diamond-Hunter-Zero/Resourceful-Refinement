package com.resourceful_refinement.content.hoverpack;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.resourceful_refinement.ResourcefulRefinementMain;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/**
 * Renders the Hoverpack's wings on the wearer. Mirrors vanilla {@code ElytraLayer#render} — same anchor on the body and
 * the same armor render type and enchantment glint — but draws {@link HoverpackWingsModel} with the Hoverpack texture.
 * The vanilla elytra layer stays on the player for vanilla elytras.
 */
@OnlyIn(Dist.CLIENT)
public class HoverpackWingsLayer<T extends LivingEntity, M extends EntityModel<T>> extends RenderLayer<T, M> {

    public static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(ResourcefulRefinementMain.MOD_ID, "textures/entity/hoverpack_wings.png");

    /**
     * Vertical anchor offset, in blocks. The Blockbench wings pivot 4px below the top of the body, where the elytra
     * pivots at the shoulder line; this lifts them back up to it.
     */
    private static final float ANCHOR_Y = -4.0F / 16.0F;
    /** Depth anchor behind the body, in blocks — the vanilla elytra's offset. */
    private static final float ANCHOR_Z = 2.0F / 16.0F;

    private final HoverpackWingsModel<T> wingsModel;

    public HoverpackWingsLayer(RenderLayerParent<T, M> renderer, EntityModelSet modelSet) {
        super(renderer);
        this.wingsModel = new HoverpackWingsModel<>(modelSet.bakeLayer(HoverpackWingsModel.LAYER_LOCATION));
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource buffer, int packedLight, T entity, float limbSwing,
                       float limbSwingAmount, float partialTicks, float ageInTicks, float netHeadYaw, float headPitch) {
        ItemStack stack = entity.getItemBySlot(EquipmentSlot.CHEST);
        if (!(stack.getItem() instanceof HoverpackItem)) {
            return;
        }
        poseStack.pushPose();
        poseStack.translate(0.0F, ANCHOR_Y, ANCHOR_Z);
        // Face the model's outer (turbine) side away from the wearer — see HoverpackWingsModel.
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F));
        getParentModel().copyPropertiesTo(wingsModel);
        wingsModel.setupAnim(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
        VertexConsumer consumer = ItemRenderer.getArmorFoilBuffer(buffer, RenderType.armorCutoutNoCull(TEXTURE), stack.hasFoil());
        wingsModel.renderToBuffer(poseStack, consumer, packedLight, OverlayTexture.NO_OVERLAY);
        HoverpackExhaustFx.capture(entity, poseStack, wingsModel, partialTicks);
        poseStack.popPose();
    }

    /** Adds a Hoverpack wings layer to each player skin renderer. Called from an {@code AddLayers} subscriber. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void register(EntityRenderersEvent.AddLayers event) {
        for (var skinModel : event.getSkins()) {
            EntityRenderer<? extends Player> renderer = event.getSkin(skinModel);
            if (renderer instanceof LivingEntityRenderer livingRenderer) {
                livingRenderer.addLayer(new HoverpackWingsLayer(livingRenderer, event.getEntityModels()));
            }
        }
    }
}
