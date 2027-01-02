package com.resourceful_refinement.content.glare.wrench;

import com.mojang.blaze3d.vertex.PoseStack;
import com.resourceful_refinement.ResourcefulRefinementMain;
import com.resourceful_refinement.registry.ModDataComponents;
import net.createmod.catnip.animation.AnimationTickHolder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * Draws the Relay Wrench's entity model. The item JSON parents {@code minecraft:builtin/entity} and holds the
 * per-context display transforms, so this draws in block space (0..1) with the wrench standing upright.
 */
public class RelayWrenchItemRenderer extends BlockEntityWithoutLevelRenderer {

    public static final RelayWrenchItemRenderer INSTANCE = new RelayWrenchItemRenderer();

    public static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(
            ResourcefulRefinementMain.MOD_ID, "textures/item/relay_wrench.png");
    /** Used while the wrench holds a GLARE node position and is waiting to link it. */
    public static final ResourceLocation LINKED_TEXTURE = ResourceLocation.fromNamespaceAndPath(
            ResourcefulRefinementMain.MOD_ID, "textures/item/relay_wrench_linked.png");

    /** Lens spin rates, radians per tick: one turn about Y every ~10s, about X every ~16s. */
    private static final float LENS_Y_SPEED = (float) (2 * Math.PI / 200);
    private static final float LENS_X_SPEED = (float) (2 * Math.PI / 320);

    private RelayWrenchModel model;

    private RelayWrenchItemRenderer() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack ms, MultiBufferSource buffer,
                             int light, int overlay) {
        if (model == null) {
            model = new RelayWrenchModel(Minecraft.getInstance().getEntityModels().bakeLayer(RelayWrenchModel.LAYER_LOCATION));
        }

        float time = AnimationTickHolder.getRenderTime();
        model.setLensRotation(time * LENS_X_SPEED, time * LENS_Y_SPEED);

        boolean linking = stack.has(ModDataComponents.RELAY_WRENCH_TARGET.get());
        ResourceLocation texture = linking ? LINKED_TEXTURE : TEXTURE;

        ms.pushPose();
        // Entity model space (y down, 24px ground plane) into block space with the base on y = 0
        ms.translate(0.5, 1.4, 0.5);
        ms.scale(1, -1, -1);
        model.render(ms, buffer.getBuffer(RenderType.entityCutoutNoCull(texture)), light, overlay);
        ms.popPose();
    }
}
