package com.resourceful_refinement.content.bucket_excavator.recipe;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.resourceful_refinement.ResourcefulRefinementMain;
import com.resourceful_refinement.content.bucket_excavator.BucketExcavatorBlockEntity;
import com.resourceful_refinement.content.bucket_excavator.BucketExcavatorModel;
import com.resourceful_refinement.content.bucket_excavator.BucketExcavatorRenderer;
import com.resourceful_refinement.content.mineral_deposit.MineralDepositBlockEntity;
import com.resourceful_refinement.content.mineral_deposit.MineralDepositModel;
import com.resourceful_refinement.content.mineral_deposit.MineralDepositVisual;
import com.resourceful_refinement.content.mineral_deposit.MineralDepositVisuals;
import com.resourceful_refinement.registry.ModBlocks;
import com.simibubi.create.content.processing.recipe.ProcessingOutput;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.SpriteCoordinateExpander;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.client.model.data.ModelData;

import java.util.List;

/**
 * Placeholder JEI category for Bucket Excavator extraction. Two backdrops share one layout:
 * {@code jei_excavation_gui} (up to 2 outputs) and {@code jei_excavation_gui_quad} (3-4 outputs), both composed
 * from pieces of the drill pylon and tesla coil backdrops.
 *
 * <p>The preview shows the excavator (default facing, north) with its wheel turning through a patch of the
 * recipe's mined block below it. Mineral deposit recipes draw the patch as deposits of the recipe's mineral, using
 * the same base/deposit visuals as {@code MineralDepositRenderer}.
 */
public class ExcavationRecipeCategory implements IRecipeCategory<ExcavationRecipe> {

    public static final RecipeType<ExcavationRecipe> TYPE =
            RecipeType.create(ResourcefulRefinementMain.MOD_ID, "excavation", ExcavationRecipe.class);

    private static final ResourceLocation DUAL_TEXTURE = ResourceLocation.fromNamespaceAndPath(
            ResourcefulRefinementMain.MOD_ID, "textures/gui/jei/jei_excavation_gui.png");
    private static final ResourceLocation QUAD_TEXTURE = ResourceLocation.fromNamespaceAndPath(
            ResourcefulRefinementMain.MOD_ID, "textures/gui/jei/jei_excavation_gui_quad.png");
    private static final ResourceLocation DROP_BOX_TEXTURE = ResourceLocation.fromNamespaceAndPath(
            ResourcefulRefinementMain.MOD_ID, "textures/gui/jei/percentile_drop_box.png");

    private static final int WIDTH = 176;
    private static final int HEIGHT = 114;
    private static final int MAX_OUTPUTS = 4;

    // --- Slots (top-left of the 16x16 item area) ---
    private static final int SOURCE_X = 10;
    private static final int SOURCE_Y = 9;
    private static final int[] OUTPUT_X = {117, 146};
    private static final int[] DUAL_OUTPUT_Y = {35};
    private static final int[] QUAD_OUTPUT_Y = {19, 51}; // two rows centred on the output arrow (y=43)

    // --- Percentile drop box, centred under its slot ---
    private static final int DROP_BOX_WIDTH = 24;
    private static final int DROP_BOX_HEIGHT = 10;
    private static final int DROP_BOX_OFFSET_Y = 19;

    // --- Time / RPM boxes (text centre points) ---
    private static final int TIME_LABEL_X = 33;
    private static final int TIME_LABEL_Y = 90;
    private static final int RPM_LABEL_X = 29;
    private static final int RPM_LABEL_Y = 104;

    // --- Preview camera (world space: the excavator block at the origin, facing north) ---
    private static final float PREVIEW_CENTRE_X = 76;
    private static final float PREVIEW_CENTRE_Y = 42;
    private static final float PREVIEW_SCALE = 11F; // px per block
    private static final float PREVIEW_PITCH = 25F;
    /** Side-on to the wheel, so the wheel sits front-left towards the source slot and the body back-right. */
    private static final float PREVIEW_YAW = 120F;
    /** World point the camera centres on: between the excavator body and its wheel. */
    private static final float FOCUS_X = 0.5F, FOCUS_Y = 0.25F, FOCUS_Z = -1.5F;

    // --- Mined patch: under the wheel, matching the excavation region's depth (1-5 blocks in front) ---
    private static final int PATCH_Y = -2;
    private static final int PATCH_HALF_WIDTH = 1;
    private static final int PATCH_DEPTH = BucketExcavatorBlockEntity.EXCAVATION_REGION_DEPTH;

    private static final float LABEL_SCALE = 0.75F;
    private static final int LIGHT_GREY = 0xFFF5F5F5;

    private final IDrawable dualBackground;
    private final IDrawable quadBackground;
    private final IDrawable dropBox;
    private final IDrawable icon;

    private BucketExcavatorModel excavatorModel;
    private MineralDepositModel depositModel;

    public ExcavationRecipeCategory(IGuiHelper helper) {
        dualBackground = helper.createDrawable(DUAL_TEXTURE, 0, 0, WIDTH, HEIGHT);
        quadBackground = helper.createDrawable(QUAD_TEXTURE, 0, 0, WIDTH, HEIGHT);
        dropBox = helper.drawableBuilder(DROP_BOX_TEXTURE, 0, 0, DROP_BOX_WIDTH, DROP_BOX_HEIGHT)
                .setTextureSize(DROP_BOX_WIDTH, DROP_BOX_HEIGHT)
                .build();
        icon = helper.createDrawableItemStack(new ItemStack(ModBlocks.BUCKET_EXCAVATOR.get()));
    }

    @Override
    public RecipeType<ExcavationRecipe> getRecipeType() {
        return TYPE;
    }

    @Override
    public Component getTitle() {
        return Component.literal("Bucket Excavation");
    }

    @Override
    public int getWidth() {
        return WIDTH;
    }

    @Override
    public int getHeight() {
        return HEIGHT;
    }

    @Override
    public IDrawable getIcon() {
        return icon;
    }

    // -------------------------------------------------------------------------
    // Slots
    // -------------------------------------------------------------------------

    private static boolean usesQuadLayout(ExcavationRecipe recipe) {
        return recipe.getRollableResults().size() > 2;
    }

    private static int[] outputPosition(ExcavationRecipe recipe, int index) {
        int[] rows = usesQuadLayout(recipe) ? QUAD_OUTPUT_Y : DUAL_OUTPUT_Y;
        return new int[]{OUTPUT_X[index % 2], rows[index / 2]};
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, ExcavationRecipe recipe, IFocusGroup focuses) {
        // The mined block; for mineral deposit recipes, the deposit, with the required mineral named in its tooltip
        ItemStack sourceStack = recipe.getMinedBlock() == ModBlocks.MINERAL_DEPOSIT.get()
                ? MineralDepositBlockEntity.createItem(recipe.requiresMineralType() ? recipe.getMineralBlock() : Blocks.STONE)
                : new ItemStack(recipe.getMinedBlock());
        var source = builder.addSlot(RecipeIngredientRole.INPUT, SOURCE_X, SOURCE_Y).addItemStack(sourceStack);
        if (recipe.requiresMineralType()) {
            Block mineral = recipe.getMineralBlock();
            source.addRichTooltipCallback((view, tooltip) -> tooltip.add(
                    Component.literal("Mineral: ").withStyle(ChatFormatting.GRAY)
                            .append(mineral.getName().withStyle(ChatFormatting.WHITE))));
        }

        List<ProcessingOutput> outputs = recipe.getRollableResults();
        for (int i = 0; i < Math.min(outputs.size(), MAX_OUTPUTS); i++) {
            int[] pos = outputPosition(recipe, i);
            builder.addSlot(RecipeIngredientRole.OUTPUT, pos[0], pos[1]).addItemStack(outputs.get(i).getStack());
        }
    }

    // -------------------------------------------------------------------------
    // Drawing
    // -------------------------------------------------------------------------

    @Override
    public void draw(ExcavationRecipe recipe, IRecipeSlotsView recipeSlotsView, GuiGraphics guiGraphics,
                     double mouseX, double mouseY) {
        Font font = Minecraft.getInstance().font;
        (usesQuadLayout(recipe) ? quadBackground : dualBackground).draw(guiGraphics);

        List<ProcessingOutput> outputs = recipe.getRollableResults();
        for (int i = 0; i < Math.min(outputs.size(), MAX_OUTPUTS); i++) {
            float chance = outputs.get(i).getChance();
            if (chance >= 1) continue;
            int[] pos = outputPosition(recipe, i);
            int boxX = pos[0] + 8 - DROP_BOX_WIDTH / 2;
            int boxY = pos[1] + DROP_BOX_OFFSET_Y;
            dropBox.draw(guiGraphics, boxX, boxY);
            drawLabel(guiGraphics, font, formatChance(chance), boxX + DROP_BOX_WIDTH / 2F, boxY + DROP_BOX_HEIGHT / 2F - 1,
                    DROP_BOX_WIDTH - 2, LIGHT_GREY);
        }

        // The excavator runs a fixed extraction cycle (recipes do not set their own duration); time scales with speed
        drawLabel(guiGraphics, font, String.format("%.1fs", BucketExcavatorBlockEntity.PROCESSING_CYCLE_DURATION / 20f),
                TIME_LABEL_X, TIME_LABEL_Y, 34, LIGHT_GREY);
        drawLabel(guiGraphics, font, "@ " + BucketExcavatorBlockEntity.getMinSpeedThreshold() + " RPM",
                RPM_LABEL_X, RPM_LABEL_Y, 44, LIGHT_GREY);

        renderPreview(guiGraphics, recipe);
    }

    private static String formatChance(float chance) {
        float percent = chance * 100;
        return (percent == Math.round(percent) ? String.valueOf(Math.round(percent)) : String.format("%.1f", percent)) + "%";
    }

    private static void drawLabel(GuiGraphics guiGraphics, Font font, String text, float centreX, float centreY,
                                  int maxWidth, int colour) {
        int width = font.width(text);
        float scale = Math.min(LABEL_SCALE, maxWidth / (float) width);
        PoseStack pose = guiGraphics.pose();
        pose.pushPose();
        pose.translate(centreX, centreY, 0);
        pose.scale(scale, scale, 1);
        guiGraphics.drawString(font, text, -width / 2, -font.lineHeight / 2 + 1, colour, false);
        pose.popPose();
    }

    // -------------------------------------------------------------------------
    // Preview
    // -------------------------------------------------------------------------

    private void renderPreview(GuiGraphics guiGraphics, ExcavationRecipe recipe) {
        prepareModels();
        Minecraft minecraft = Minecraft.getInstance();
        int light = LightTexture.FULL_BRIGHT;
        int overlay = OverlayTexture.NO_OVERLAY;
        MultiBufferSource.BufferSource buffers = guiGraphics.bufferSource();

        PoseStack pose = guiGraphics.pose();
        pose.pushPose();
        pose.translate(PREVIEW_CENTRE_X, PREVIEW_CENTRE_Y, 100);
        pose.scale(PREVIEW_SCALE, -PREVIEW_SCALE, PREVIEW_SCALE);
        pose.mulPose(Axis.XP.rotationDegrees(PREVIEW_PITCH));
        pose.mulPose(Axis.YP.rotationDegrees(PREVIEW_YAW));
        pose.translate(-FOCUS_X, -FOCUS_Y, -FOCUS_Z);

        // Mined patch below the wheel (in front of the excavator = -Z for north)
        for (int dx = -PATCH_HALF_WIDTH; dx <= PATCH_HALF_WIDTH; dx++) {
            for (int depth = 1; depth <= PATCH_DEPTH; depth++) {
                pose.pushPose();
                pose.translate(dx, PATCH_Y, -depth);
                renderMinedBlock(pose, buffers, recipe, light, overlay);
                pose.popPose();
            }
        }

        // Excavator, as BucketExcavatorRenderer draws it, wheel turning
        long wheelTime = minecraft.level != null
                ? (long) ((minecraft.level.getGameTime() + minecraft.getTimer().getGameTimeDeltaPartialTick(true)) * 50F)
                : Util.getMillis();
        excavatorModel.animateWheel(wheelTime);
        pose.pushPose();
        pose.translate(0.5, 1.5, 0.5);
        pose.scale(1, -1, -1);
        pose.mulPose(Axis.YP.rotationDegrees(Direction.NORTH.toYRot()));
        excavatorModel.render(pose, buffers.getBuffer(RenderType.entityCutout(BucketExcavatorRenderer.TEXTURE)), light, overlay);
        pose.popPose();

        buffers.endBatch();
        pose.popPose();
    }

    /** One block of the mined patch at the pose's block origin. */
    private void renderMinedBlock(PoseStack pose, MultiBufferSource buffers, ExcavationRecipe recipe, int light, int overlay) {
        BlockRenderDispatcher blockRenderer = Minecraft.getInstance().getBlockRenderer();
        Block mined = recipe.getMinedBlock();
        if (mined != ModBlocks.MINERAL_DEPOSIT.get()) {
            blockRenderer.renderSingleBlock(mined.defaultBlockState(), pose, buffers, light, overlay);
            return;
        }

        // Mineral deposit: base mineral cube plus the deposit model skinned with the deposit material's sprite
        Block associated = recipe.requiresMineralType() ? recipe.getMineralBlock() : Blocks.STONE;
        MineralDepositVisual visual = MineralDepositVisuals.get(associated).orElse(null);
        Block baseBlock = visual != null ? visual.baseMineral() : associated;
        Block depositBlock = visual != null ? visual.depositMaterial() : associated;

        blockRenderer.renderSingleBlock(baseBlock.defaultBlockState(), pose, buffers, light, overlay);
        TextureAtlasSprite sprite = blockRenderer.getBlockModel(depositBlock.defaultBlockState()).getParticleIcon(ModelData.EMPTY);
        VertexConsumer consumer = new SpriteCoordinateExpander(buffers.getBuffer(RenderType.cutout()), sprite);
        pose.pushPose();
        pose.translate(0.5, 1.5, 0.5);
        pose.scale(-1, -1, 1);
        depositModel.render(pose, consumer, light, overlay);
        pose.popPose();
    }

    private void prepareModels() {
        if (excavatorModel != null) return;
        EntityModelSet models = Minecraft.getInstance().getEntityModels();
        excavatorModel = new BucketExcavatorModel(models.bakeLayer(BucketExcavatorModel.LAYER_LOCATION));
        depositModel = new MineralDepositModel(models.bakeLayer(MineralDepositModel.LAYER_LOCATION));
    }
}
