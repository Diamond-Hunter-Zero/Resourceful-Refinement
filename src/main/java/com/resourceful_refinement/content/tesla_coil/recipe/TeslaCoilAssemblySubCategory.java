package com.resourceful_refinement.content.tesla_coil.recipe;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.resourceful_refinement.content.tesla_coil.TeslaCoilHeadModel;
import com.resourceful_refinement.content.tesla_coil.TeslaCoilRenderer;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.compat.jei.category.animations.AnimatedKinetics;
import com.simibubi.create.compat.jei.category.sequencedAssembly.SequencedAssemblySubCategory;
import com.simibubi.create.content.processing.sequenced.SequencedRecipe;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;

/**
 * The Tesla Coil step column in Create's Sequenced Assembly JEI page, drawn as the real charging setup: a depot in
 * the same place Create's deploying/pressing steps draw theirs, with a coil behind and a coil in front of the space
 * above it, both facing that space and spinning. The charge count sits above.
 *
 * <p>Uses Create's {@code AnimatedDeployer} camera and block placement, so the depot lines up with the other steps:
 * pose (-7, 50) at 0.75 scale, then (width / 2, 0, 100), X -15.5 degrees, Y 22.5 degrees, 20 px per block, with the
 * depot at local (0, 2, 0). Catnip's local units run GUI-down before the block is flipped world-up, so the depot fills
 * local y 1..2 and the item space above it is local y 0..1.
 */
public class TeslaCoilAssemblySubCategory extends SequencedAssemblySubCategory {

    private static final float BLOCK_SCALE = 20F;

    private TeslaCoilHeadModel coilModel;

    public TeslaCoilAssemblySubCategory() {
        super(25);
    }

    @Override
    public void draw(SequencedRecipe<?> recipe, GuiGraphics graphics, double mouseX, double mouseY, int index) {
        PoseStack ms = graphics.pose();
        int centre = getWidth() / 2;

        ms.pushPose();
        ms.translate(-7, 50, 0);
        ms.scale(0.75F, 0.75F, 0.75F);
        ms.pushPose();
        ms.translate(centre, 0, 100);
        ms.mulPose(Axis.XP.rotationDegrees(-15.5F));
        ms.mulPose(Axis.YP.rotationDegrees(22.5F));

        AnimatedKinetics.defaultBlockElement(AllBlocks.DEPOT.getDefaultState())
                .atLocal(0, 2, 0)
                .scale(BLOCK_SCALE)
                .render(graphics);

        // Coils either side of the space above the depot: behind (-Z) facing south, in front (+Z) facing north
        float angle = (float) Math.toRadians(AnimatedKinetics.getCurrentAngle());
        renderCoil(graphics, -1, Direction.SOUTH, angle);
        renderCoil(graphics, 1, Direction.NORTH, angle);

        ms.popPose();
        ms.popPose();

        if (recipe.getRecipe() instanceof TeslaCoilRecipe tesla && tesla.getCharges() > 1) {
            Font font = Minecraft.getInstance().font;
            String text = "x" + tesla.getCharges();
            ms.pushPose();
            ms.translate(0, 0, 200);
            graphics.drawString(font, text, centre - font.width(text) / 2, 14, 0xFFF5F5F5, true);
            ms.popPose();
        }
    }

    /**
     * One coil in the block at local (0, 1, z), set up like a Catnip block element (scale, local offset, flip to
     * world-up), then oriented as {@link TeslaCoilRenderer} does: local up onto {@code facing}, spun about it.
     */
    private void renderCoil(GuiGraphics graphics, int z, Direction facing, float angle) {
        if (coilModel == null) {
            coilModel = new TeslaCoilHeadModel(Minecraft.getInstance().getEntityModels().bakeLayer(TeslaCoilHeadModel.LAYER_LOCATION));
        }
        PoseStack ms = graphics.pose();
        ms.pushPose();
        ms.scale(BLOCK_SCALE, BLOCK_SCALE, BLOCK_SCALE);
        ms.translate(0, 1, z);
        ms.scale(1, -1, 1); // Catnip's flipForGuiRender: world-up block space

        ms.translate(0.5, 0.5, 0.5);
        ms.mulPose(facing.getRotation());
        ms.mulPose(Axis.YP.rotation(angle * facing.getAxisDirection().getStep()));
        ms.translate(0.0, 1.0, 0.0);
        ms.scale(1.0F, -1.0F, -1.0F);

        MultiBufferSource.BufferSource buffers = graphics.bufferSource();
        coilModel.render(ms, buffers.getBuffer(RenderType.entityCutout(TeslaCoilRenderer.TEXTURE)),
                LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        buffers.endBatch();
        ms.popPose();
    }
}
