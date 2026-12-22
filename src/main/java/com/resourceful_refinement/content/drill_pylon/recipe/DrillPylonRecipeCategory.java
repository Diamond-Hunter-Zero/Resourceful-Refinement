package com.resourceful_refinement.content.drill_pylon.recipe;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.core.Direction;
import com.resourceful_refinement.ResourcefulRefinementMain;
import com.resourceful_refinement.content.drill_pylon.DrillPylonModel;
import com.resourceful_refinement.content.drill_pylon.DrillPylonRenderer;
import com.resourceful_refinement.content.drill_pylon.tint.FissureTintProfiles;
import com.resourceful_refinement.content.glare.lux.GlareLuxTransceiverModel;
import com.resourceful_refinement.content.glare.lux.LuxTransceiverRenderer;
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
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Arrays;
import java.util.List;

/**
 * JEI category for the Drill Pylon. Two backdrops share one layout: {@code jei_drill_pylon_gui} (up to 2 outputs)
 * and {@code jei_drill_pylon_gui_quad} (3-4 outputs). All coordinates are pixel positions on those textures.
 */
public class DrillPylonRecipeCategory implements IRecipeCategory<DrillPylonRecipe> {
    public static final RecipeType<DrillPylonRecipe> TYPE =
            RecipeType.create(ResourcefulRefinementMain.MOD_ID, "drill_pylon", DrillPylonRecipe.class);

    private static final ResourceLocation DUAL_TEXTURE = ResourceLocation.fromNamespaceAndPath(
            ResourcefulRefinementMain.MOD_ID, "textures/gui/jei/jei_drill_pylon_gui.png");
    private static final ResourceLocation QUAD_TEXTURE = ResourceLocation.fromNamespaceAndPath(
            ResourcefulRefinementMain.MOD_ID, "textures/gui/jei/jei_drill_pylon_gui_quad.png");
    private static final ResourceLocation LOCATION_BOX_TEXTURE = ResourceLocation.fromNamespaceAndPath(
            ResourcefulRefinementMain.MOD_ID, "textures/gui/jei/location_box.png");
    private static final ResourceLocation DROP_BOX_TEXTURE = ResourceLocation.fromNamespaceAndPath(
            ResourcefulRefinementMain.MOD_ID, "textures/gui/jei/percentile_drop_box.png");

    private static final int WIDTH = 176;
    private static final int HEIGHT = 114;
    private static final int MAX_OUTPUTS = 4;

    // --- Slots (top-left of the 16x16 item area, 1px inside each frame) ---
    private static final int SOURCE_X = 16;
    private static final int SOURCE_Y = 59;
    private static final int[] OUTPUT_X = {117, 146};
    private static final int[] DUAL_OUTPUT_Y = {35};
    private static final int[] QUAD_OUTPUT_Y = {14, 46};

    // --- Location box (top-left, only when the recipe sets a location); label box is x 15..62, y 1..12 of the texture ---
    private static final int LOCATION_BOX_X = 6;
    private static final int LOCATION_BOX_Y = 3;
    private static final int LOCATION_BOX_WIDTH = 64;
    private static final int LOCATION_BOX_HEIGHT = 14;
    private static final float LOCATION_LABEL_X = LOCATION_BOX_X + 39;
    private static final float LOCATION_LABEL_Y = LOCATION_BOX_Y + 6.5F;
    private static final int LOCATION_LABEL_MAX_WIDTH = 44;

    // --- Percentile drop box, centred under its slot ---
    private static final int DROP_BOX_WIDTH = 24;
    private static final int DROP_BOX_HEIGHT = 10;
    private static final int DROP_BOX_OFFSET_Y = 19; // from the slot's item area top

    // --- Bottom section (text centre points) ---
    private static final int TIME_LABEL_X = 28;
    private static final int TIME_LABEL_Y = 104;
    private static final int LUX_LABEL_X = 155;
    private static final int LUX_MAX_LABEL_Y = 88;
    private static final int LUX_MIN_LABEL_Y = 104;

    // --- Lux graph plot area (above the baseline at y=107, left of the axis ticks at x=134) ---
    private static final int GRAPH_LEFT = 55;
    private static final int GRAPH_RIGHT = 132; // exclusive
    private static final int GRAPH_TOP = 83;
    private static final int GRAPH_BOTTOM = 107; // exclusive; the baseline row

    // --- Assembly preview area (between the source slot and the output arrow, above the graph) ---
    private static final float PREVIEW_CENTRE_X = 72;
    private static final float PREVIEW_BOTTOM_Y = 66; // the drill bit hangs ~1 block below this, clear of the graph
    private static final float PREVIEW_SCALE = 8.5F; // px per block; the full stack is 6 blocks tall

    // --- Text ---
    private static final float LABEL_SCALE = 0.75F;
    private static final int LIGHT_GREY = 0xFFF5F5F5;
    private static final int LUX_COLOUR = 0xFF2A9FC0;
    private static final int NO_LUX_COLOUR = 0xFF1B7B98;
    private static final int GRAPH_BAR_COLOUR = 0xFF2A9FC0;

    private final IDrawable dualBackground;
    private final IDrawable quadBackground;
    private final IDrawable dropBox;
    private final IDrawable locationBox;
    private final IDrawable icon;

    private DrillPylonModel drillModel;
    private GlareLuxTransceiverModel transceiverModel;

    public DrillPylonRecipeCategory(IGuiHelper helper) {
        dualBackground = helper.createDrawable(DUAL_TEXTURE, 0, 0, WIDTH, HEIGHT);
        quadBackground = helper.createDrawable(QUAD_TEXTURE, 0, 0, WIDTH, HEIGHT);
        dropBox = helper.drawableBuilder(DROP_BOX_TEXTURE, 0, 0, DROP_BOX_WIDTH, DROP_BOX_HEIGHT)
                .setTextureSize(DROP_BOX_WIDTH, DROP_BOX_HEIGHT)
                .build();
        locationBox = helper.drawableBuilder(LOCATION_BOX_TEXTURE, 0, 0, LOCATION_BOX_WIDTH, LOCATION_BOX_HEIGHT)
                .setTextureSize(LOCATION_BOX_WIDTH, LOCATION_BOX_HEIGHT)
                .build();
        icon = helper.createDrawableItemStack(new ItemStack(ModBlocks.DRILL_PYLON_HEAD.get()));
    }

    @Override
    public RecipeType<DrillPylonRecipe> getRecipeType() {
        return TYPE;
    }

    @Override
    public Component getTitle() {
        return Component.translatable("recipe.resourceful_refinement.drill_pylon");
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

    private static boolean usesQuadLayout(DrillPylonRecipe recipe) {
        return recipe.getRollableResults().size() > 2;
    }

    /** Item-area top-left of output slot {@code index}, in reading order (left-right, then top-bottom). */
    private static int[] outputPosition(DrillPylonRecipe recipe, int index) {
        int[] rows = usesQuadLayout(recipe) ? QUAD_OUTPUT_Y : DUAL_OUTPUT_Y;
        return new int[]{OUTPUT_X[index % 2], rows[index / 2]};
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, DrillPylonRecipe recipe, IFocusGroup focuses) {
        builder.addSlot(RecipeIngredientRole.INPUT, SOURCE_X, SOURCE_Y).addItemStack(new ItemStack(recipe.getSourceItem()));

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
    public void draw(DrillPylonRecipe recipe, IRecipeSlotsView recipeSlotsView, GuiGraphics guiGraphics,
                     double mouseX, double mouseY) {
        Font font = Minecraft.getInstance().font;
        (usesQuadLayout(recipe) ? quadBackground : dualBackground).draw(guiGraphics);

        recipe.getLocation().ifPresent(location -> {
            locationBox.draw(guiGraphics, LOCATION_BOX_X, LOCATION_BOX_Y);
            drawLabel(guiGraphics, font, location, LOCATION_LABEL_X, LOCATION_LABEL_Y, LOCATION_LABEL_MAX_WIDTH, LIGHT_GREY);
        });

        // Drop chances for non-guaranteed outputs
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

        drawLabel(guiGraphics, font, String.format("%.0fs", recipe.getProcessingDuration() / 20f),
                TIME_LABEL_X, TIME_LABEL_Y, 24, LIGHT_GREY);

        // Lux: graph and min/max when the recipe has a curve, otherwise a "No Lux" placeholder
        int[] curve = recipe.getLuxCurveArray();
        boolean usesLux = recipe.requiresLux();
        if (usesLux) {
            int maxLux = Arrays.stream(curve).max().orElse(0);
            int minLux = Arrays.stream(curve).min().orElse(0);
            drawLuxGraph(guiGraphics, curve, maxLux);
            drawLabel(guiGraphics, font, maxLux + " Lux", LUX_LABEL_X, LUX_MAX_LABEL_Y, 26, LUX_COLOUR);
            drawLabel(guiGraphics, font, minLux + " Lux", LUX_LABEL_X, LUX_MIN_LABEL_Y, 26, LUX_COLOUR);
        } else {
            String noLux = "- No Lux -";
            guiGraphics.drawString(font, noLux, (GRAPH_LEFT + GRAPH_RIGHT) / 2 - font.width(noLux) / 2,
                    (GRAPH_TOP + GRAPH_BOTTOM) / 2 - font.lineHeight / 2, NO_LUX_COLOUR, false);
        }

        renderAssemblyPreview(guiGraphics, recipe, usesLux);
    }

    private static String formatChance(float chance) {
        float percent = chance * 100;
        return (percent == Math.round(percent) ? String.valueOf(Math.round(percent)) : String.format("%.1f", percent)) + "%";
    }

    /** Draws text centred on (centreX, centreY) at {@link #LABEL_SCALE}, shrunk further if wider than maxWidth. */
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

    /** One bar per curve entry, scaled so the curve's peak fills the full plot height. */
    private static void drawLuxGraph(GuiGraphics guiGraphics, int[] curve, int maxLux) {
        if (curve.length == 0 || maxLux <= 0) return;
        int plotWidth = GRAPH_RIGHT - GRAPH_LEFT;
        int plotHeight = GRAPH_BOTTOM - GRAPH_TOP;
        for (int i = 0; i < curve.length; i++) {
            int x0 = GRAPH_LEFT + Math.round(i * plotWidth / (float) curve.length);
            int x1 = GRAPH_LEFT + Math.round((i + 1) * plotWidth / (float) curve.length);
            if (x1 - x0 > 2) x1 -= 1; // 1px gap between bars when there is room
            int barHeight = Math.round(Math.max(0, curve[i]) * plotHeight / (float) maxLux);
            if (barHeight <= 0) continue;
            guiGraphics.fill(x0, GRAPH_BOTTOM - barHeight, x1, GRAPH_BOTTOM, GRAPH_BAR_COLOUR);
        }
    }

    /**
     * Renders, bottom to top: the Crystal Fissure Bud tinted for the recipe's source item, the assembled
     * Drill Pylon above it (bit spinning), and a Lux Transceiver on top when the recipe uses Lux. Works in
     * world space with the pylon head's block at the origin; the bud is the block below it and the
     * transceiver sits on the Lux socket, 4 blocks above.
     */
    private void renderAssemblyPreview(GuiGraphics guiGraphics, DrillPylonRecipe recipe, boolean usesLux) {
        prepareModels();
        Minecraft minecraft = Minecraft.getInstance();
        int light = LightTexture.FULL_BRIGHT;
        int overlay = OverlayTexture.NO_OVERLAY;

        PoseStack pose = guiGraphics.pose();
        pose.pushPose();
        // Anchor the bud's bottom-centre at the bottom of the preview area
        pose.translate(PREVIEW_CENTRE_X, PREVIEW_BOTTOM_Y, 100);
        pose.scale(PREVIEW_SCALE, -PREVIEW_SCALE, PREVIEW_SCALE);
        pose.mulPose(Axis.XP.rotationDegrees(25));
        pose.mulPose(Axis.YP.rotationDegrees(225));
        pose.translate(-0.5, 1, -0.5); // head block origin; the bud occupies y -1..0

        MultiBufferSource.BufferSource buffers = guiGraphics.bufferSource();

        // Crystal Fissure Bud, tinted like CrystalFissureBudRenderer
        RegistryAccess access = minecraft.level != null ? minecraft.level.registryAccess() : null;
        int colour = FissureTintProfiles.get(recipe.getSourceItem(), access).colorAt(minecraft.level != null
                ? minecraft.level.getGameTime() + minecraft.getTimer().getGameTimeDeltaPartialTick(true)
                : Util.getMillis() / 50.0);
        BlockState budState = ModBlocks.CRYSTAL_FISSURE_BUD.get().defaultBlockState();
        BlockRenderDispatcher blockRenderer = minecraft.getBlockRenderer();
        pose.pushPose();
        pose.translate(0, -1, 0);
        blockRenderer.getModelRenderer().renderModel(pose.last(), buffers.getBuffer(RenderType.translucent()), budState,
                blockRenderer.getBlockModel(budState),
                ((colour >> 16) & 0xFF) / 255F, ((colour >> 8) & 0xFF) / 255F, (colour & 0xFF) / 255F, light, overlay);
        pose.popPose();

        // Assembled drill pylon, as DrillPylonRenderer draws it for a north front, bit spinning
        float spinSeconds = (Util.getMillis() % 750L) / 1000F;
        drillModel.applyAnimation(DrillPylonModel.drill_spin_loop, spinSeconds, 0);
        pose.pushPose();
        pose.translate(0.5, 0.5, 0.5);
        pose.scale(1, -1, -1);
        pose.mulPose(Axis.YP.rotationDegrees(Direction.NORTH.toYRot()));
        drillModel.render(pose, buffers.getBuffer(RenderType.entityCutout(DrillPylonRenderer.TEXTURE)), light, overlay);
        pose.popPose();

        // Lux Transceiver on the Lux socket, using LuxTransceiverRenderer's facing=UP transform so it reads upright
        if (usesLux) {
            pose.pushPose();
            pose.translate(0, 4, 0);
            pose.translate(0.5, 0.5, -0.5);
            pose.scale(1, -1, -1);
            pose.mulPose(Axis.XP.rotationDegrees(-90));
            transceiverModel.render(pose, buffers.getBuffer(RenderType.entityCutout(LuxTransceiverRenderer.TEXTURE)), light, overlay);
            pose.popPose();
        }

        buffers.endBatch();
        pose.popPose();
    }

    private void prepareModels() {
        if (drillModel != null) return;
        EntityModelSet models = Minecraft.getInstance().getEntityModels();
        drillModel = new DrillPylonModel(models.bakeLayer(DrillPylonModel.LAYER_LOCATION));
        transceiverModel = new GlareLuxTransceiverModel(models.bakeLayer(GlareLuxTransceiverModel.LAYER_LOCATION));
    }
}
