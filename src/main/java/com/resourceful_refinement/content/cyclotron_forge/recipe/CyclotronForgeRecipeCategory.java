package com.resourceful_refinement.content.cyclotron_forge.recipe;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.resourceful_refinement.ResourcefulRefinementMain;
import com.resourceful_refinement.content.cyclotron_forge.CyclotronBackModel;
import com.resourceful_refinement.content.cyclotron_forge.CyclotronCoilModel;
import com.resourceful_refinement.content.cyclotron_forge.CyclotronForgeRenderer;
import com.resourceful_refinement.content.cyclotron_forge.CyclotronFrontModel;
import com.resourceful_refinement.registry.ModBlocks;
import com.resourceful_refinement.utilities.recipe.JeiFluidSlots;
import com.simibubi.create.content.processing.recipe.ProcessingOutput;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.crafting.SizedIngredient;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.crafting.SizedFluidIngredient;

import java.util.Arrays;
import java.util.List;

/**
 * JEI category for the Cyclotron Forge. All coordinates below are pixel positions on
 * {@code textures/gui/jei/jei_cyclotron_forge_backdrop.png}.
 */
public class CyclotronForgeRecipeCategory implements IRecipeCategory<CyclotronForgeRecipe> {
    public static final RecipeType<CyclotronForgeRecipe> TYPE =
            RecipeType.create(ResourcefulRefinementMain.MOD_ID, "cyclotron_forge", CyclotronForgeRecipe.class);

    private static final ResourceLocation FLUID_VOLUME_BOX_TEXTURE = ResourceLocation.fromNamespaceAndPath(
            ResourcefulRefinementMain.MOD_ID, "textures/gui/jei/fluid_volume_box.png");
    private static final ResourceLocation BACKGROUND_TEXTURE = ResourceLocation.fromNamespaceAndPath(
            ResourcefulRefinementMain.MOD_ID, "textures/gui/jei/jei_cyclotron_forge_backdrop.png");

    /** Taller than the other categories (82px) to fit the Lux graph section below the divider. */
    private static final int WIDTH = 176;
    private static final int HEIGHT = 114;

    // --- Slots (top-left of the 16x16 item area, 1px inside each 18px frame) ---
    private static final int ITEM_INPUT_X = 8;
    private static final int FLUID_INPUT_X = 32;
    private static final int INPUT_ROW_1_Y = 8;
    private static final int INPUT_ROW_2_Y = 43;
    private static final int OUTPUT_X = 141;
    private static final int ITEM_OUTPUT_Y = 15;
    private static final int FLUID_OUTPUT_Y = 39;

    // --- Fluid volume boxes (top-left; only drawn when the slot above holds a fluid) ---
    private static final int FLUID_BOX_WIDTH = 34;
    private static final int FLUID_BOX_HEIGHT = 11;
    private static final int FLUID_INPUT_BOX_X = 23;
    private static final int FLUID_INPUT_BOX_1_Y = 27;
    private static final int FLUID_INPUT_BOX_2_Y = 62;
    private static final int FLUID_OUTPUT_BOX_X = 132;
    private static final int FLUID_OUTPUT_BOX_Y = 58;

    // --- Label boxes (text centre points) ---
    private static final int FLUID_INPUT_LABEL_X = 40;
    private static final int FLUID_INPUT_LABEL_1_Y = 32;
    private static final int FLUID_INPUT_LABEL_2_Y = 67;
    private static final int FLUID_OUTPUT_LABEL_X = 149;
    private static final int FLUID_OUTPUT_LABEL_Y = 63;
    private static final int COIL_LABEL_X = 89;
    private static final int COIL_LABEL_Y = 67;
    private static final int TIME_LABEL_X = 28;
    private static final int TIME_LABEL_Y = 87;
    private static final int RPM_LABEL_X = 24;
    private static final int RPM_LABEL_Y = 104;
    private static final int LUX_LABEL_X = 157;
    private static final int LUX_MAX_LABEL_Y = 88;
    private static final int LUX_MIN_LABEL_Y = 104;

    // --- Assembly preview area (between the input and output columns, above the ruler) ---
    private static final int PREVIEW_LEFT = 60;
    private static final int PREVIEW_RIGHT = 127;
    private static final int PREVIEW_TOP = 7;
    private static final int PREVIEW_BOTTOM = 54;

    // --- Lux graph plot area (above the baseline at y=107, left of the axis ticks at x=134) ---
    private static final int GRAPH_LEFT = 55;
    private static final int GRAPH_RIGHT = 132; // exclusive
    private static final int GRAPH_TOP = 83;
    private static final int GRAPH_BOTTOM = 107; // exclusive; the baseline row

    // --- Text ---
    private static final float LABEL_SCALE = 0.75F;
    /** Light/dark grey presets shared with the other JEI categories. */
    private static final int LIGHT_GREY = 0xFFF5F5F5;
    private static final int DARK_GREY = 0xFF808080;
    private static final int LUX_COLOUR = 0xFF2A9FC0;
    private static final int GRAPH_BAR_COLOUR = 0xFF2A9FC0;

    private final IDrawable background;
    private final IDrawable icon;
    private final IDrawable fluidVolumeBox;

    private CyclotronFrontModel frontCap;
    private CyclotronBackModel backCap;
    private CyclotronCoilModel coilModel;

    public CyclotronForgeRecipeCategory(IGuiHelper guiHelper) {
        this.background = guiHelper.createDrawable(BACKGROUND_TEXTURE, 0, 0, WIDTH, HEIGHT);
        this.icon = guiHelper.createDrawableItemStack(new ItemStack(ModBlocks.CYCLOTRON_CONTROLLER.get()));
        this.fluidVolumeBox = guiHelper.drawableBuilder(FLUID_VOLUME_BOX_TEXTURE, 0, 0, FLUID_BOX_WIDTH, FLUID_BOX_HEIGHT)
                .setTextureSize(FLUID_BOX_WIDTH, FLUID_BOX_HEIGHT)
                .build();
    }

    @Override
    public RecipeType<CyclotronForgeRecipe> getRecipeType() {
        return TYPE;
    }

    @Override
    public Component getTitle() {
        return Component.literal("Cyclotron Forge");
    }

    @Override
    public IDrawable getBackground() {
        return background;
    }

    @Override
    public IDrawable getIcon() {
        return icon;
    }

    // -------------------------------------------------------------------------
    // Slots
    // -------------------------------------------------------------------------

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, CyclotronForgeRecipe recipe, IFocusGroup focuses) {
        List<SizedIngredient> itemInputs = recipe.getCombinedIngredients();
        addItemInput(builder, itemInputs, 0, INPUT_ROW_1_Y);
        addItemInput(builder, itemInputs, 1, INPUT_ROW_2_Y);

        List<SizedFluidIngredient> fluidInputs = recipe.getFluidIngredients();
        addFluidInput(builder, fluidInputs, 0, INPUT_ROW_1_Y);
        addFluidInput(builder, fluidInputs, 1, INPUT_ROW_2_Y);

        List<ProcessingOutput> itemOutputs = recipe.getRollableResults();
        if (!itemOutputs.isEmpty()) {
            builder.addSlot(RecipeIngredientRole.OUTPUT, OUTPUT_X, ITEM_OUTPUT_Y)
                    .addItemStack(itemOutputs.getFirst().getStack());
        }

        List<FluidStack> fluidOutputs = recipe.getFluidResults();
        if (!fluidOutputs.isEmpty()) {
            FluidStack fluid = fluidOutputs.getFirst();
            JeiFluidSlots.withVolume(builder.addSlot(RecipeIngredientRole.OUTPUT, OUTPUT_X, FLUID_OUTPUT_Y),
                    fluid.getFluid(), fluid.getAmount());
        }
    }

    private static void addItemInput(IRecipeLayoutBuilder builder, List<SizedIngredient> inputs, int index, int y) {
        if (inputs.size() <= index || inputs.get(index).ingredient().isEmpty()) return;
        SizedIngredient ingredient = inputs.get(index);
        List<ItemStack> stacks = Arrays.stream(ingredient.getItems())
                .map(ItemStack::copy)
                .peek(stack -> stack.setCount(ingredient.count()))
                .toList();
        builder.addSlot(RecipeIngredientRole.INPUT, ITEM_INPUT_X, y).addItemStacks(stacks);
    }

    private static void addFluidInput(IRecipeLayoutBuilder builder, List<SizedFluidIngredient> inputs, int index, int y) {
        if (inputs.size() <= index) return;
        SizedFluidIngredient ingredient = inputs.get(index);
        if (ingredient.getFluids().length == 0) return;
        JeiFluidSlots.withVolume(builder.addSlot(RecipeIngredientRole.INPUT, FLUID_INPUT_X, y),
                ingredient.getFluids()[0].getFluid(), ingredient.amount());
    }

    // -------------------------------------------------------------------------
    // Drawing
    // -------------------------------------------------------------------------

    @Override
    public void draw(CyclotronForgeRecipe recipe, IRecipeSlotsView recipeSlotsView, GuiGraphics guiGraphics,
                     double mouseX, double mouseY) {
        Font font = Minecraft.getInstance().font;

        // Fluid volumes
        List<SizedFluidIngredient> fluidInputs = recipe.getFluidIngredients();
        if (!fluidInputs.isEmpty()) {
            fluidVolumeBox.draw(guiGraphics, FLUID_INPUT_BOX_X, FLUID_INPUT_BOX_1_Y);
            drawLabel(guiGraphics, font, fluidInputs.get(0).amount() + "mB", FLUID_INPUT_LABEL_X, FLUID_INPUT_LABEL_1_Y, 30, LIGHT_GREY);
        }
        if (fluidInputs.size() > 1) {
            fluidVolumeBox.draw(guiGraphics, FLUID_INPUT_BOX_X, FLUID_INPUT_BOX_2_Y);
            drawLabel(guiGraphics, font, fluidInputs.get(1).amount() + "mB", FLUID_INPUT_LABEL_X, FLUID_INPUT_LABEL_2_Y, 30, LIGHT_GREY);
        }
        if (!recipe.getFluidResults().isEmpty()) {
            fluidVolumeBox.draw(guiGraphics, FLUID_OUTPUT_BOX_X, FLUID_OUTPUT_BOX_Y);
            drawLabel(guiGraphics, font, recipe.getFluidResults().getFirst().getAmount() + "mB", FLUID_OUTPUT_LABEL_X, FLUID_OUTPUT_LABEL_Y, 30, LIGHT_GREY);
        }

        // Assembly
        int coils = recipe.getCoilLength();
        drawLabel(guiGraphics, font, coils + (coils == 1 ? " coil" : " coils"), COIL_LABEL_X, COIL_LABEL_Y, 44, DARK_GREY);
        renderAssemblyPreview(guiGraphics, coils);

        // Time / RPM
        drawLabel(guiGraphics, font, String.format("%.0fs", recipe.getProcessingDuration() / 20f), TIME_LABEL_X, TIME_LABEL_Y, 24, LIGHT_GREY);
        drawLabel(guiGraphics, font, recipe.getMinRpm() + " RPM", RPM_LABEL_X, RPM_LABEL_Y, 32, LIGHT_GREY);

        // Lux
        int[] curve = recipe.getLuxCurveArray();
        int maxLux = Arrays.stream(curve).max().orElse(0);
        int minLux = Arrays.stream(curve).min().orElse(0);
        drawLuxGraph(guiGraphics, curve, maxLux);
        drawLabel(guiGraphics, font, maxLux + " Lux", LUX_LABEL_X, LUX_MAX_LABEL_Y, 26, LUX_COLOUR);
        drawLabel(guiGraphics, font, minLux + " Lux", LUX_LABEL_X, LUX_MIN_LABEL_Y, 26, LUX_COLOUR);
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

    /**
     * One bar per curve entry, spread across the plot width and scaled so the curve's peak fills the full
     * height (the max label beside the graph gives the absolute value).
     */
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
     * Renders the assembled multiblock (front cap, coils, back cap) scaled to fit the preview area. The
     * structure is 3x3 blocks in cross-section and coils + 2 blocks long.
     */
    private void renderAssemblyPreview(GuiGraphics guiGraphics, int coils) {
        prepareModels();

        int length = coils + 2;
        // Approximate projected size at this view angle (yaw 225, pitch -20), in blocks
        float projectedWidth = 0.71F * (length + 3);
        float projectedHeight = 3 * 0.94F + 0.24F * (length + 3);
        float scale = Math.min((PREVIEW_RIGHT - PREVIEW_LEFT - 4) / projectedWidth,
                (PREVIEW_BOTTOM - PREVIEW_TOP - 4) / projectedHeight);

        PoseStack pose = guiGraphics.pose();
        pose.pushPose();
        pose.translate((PREVIEW_LEFT + PREVIEW_RIGHT) / 2F, (PREVIEW_TOP + PREVIEW_BOTTOM) / 2F, 100);
        pose.scale(-scale, scale, scale);
        pose.mulPose(Axis.XP.rotationDegrees(-20));
        pose.mulPose(Axis.YP.rotationDegrees(225));
        // Centre the structure on its own length (model origin is the front cap's centre)
        pose.translate(0, 0, -(length - 1) / 2F);

        MultiBufferSource.BufferSource buffers = guiGraphics.bufferSource();
        int light = LightTexture.FULL_BRIGHT;
        int overlay = OverlayTexture.NO_OVERLAY;
        float glowHue = CyclotronForgeRenderer.getNormalizedHue(0x78ecff);

        frontCap.render(pose, buffers.getBuffer(RenderType.entityCutout(CyclotronForgeRenderer.TEXTURE)), light, overlay);
        for (int i = 1; i <= coils; i++) {
            pose.translate(0, 0, 1);
            ResourceLocation coilTexture = i % 2 == 1 ? CyclotronForgeRenderer.COIL_WINDOW_TEXTURE : CyclotronForgeRenderer.COIL_TEXTURE;
            coilModel.renderWithInteriorTint(pose, buffers.getBuffer(RenderType.entityCutout(coilTexture)),
                    light, overlay, glowHue, 0, 0.2F);
        }
        pose.translate(0, 0, 1);
        backCap.render(pose, buffers.getBuffer(RenderType.entityCutout(CyclotronForgeRenderer.TEXTURE)), light, overlay);

        buffers.endBatch();
        pose.popPose();
    }

    private void prepareModels() {
        if (frontCap != null) return;
        EntityModelSet models = Minecraft.getInstance().getEntityModels();
        frontCap = new CyclotronFrontModel(models.bakeLayer(CyclotronFrontModel.LAYER_LOCATION));
        backCap = new CyclotronBackModel(models.bakeLayer(CyclotronBackModel.LAYER_LOCATION));
        coilModel = new CyclotronCoilModel(models.bakeLayer(CyclotronCoilModel.LAYER_LOCATION));
    }

    // -------------------------------------------------------------------------
    // Tooltips
    // -------------------------------------------------------------------------

    @Override
    public void getTooltip(ITooltipBuilder tooltip, CyclotronForgeRecipe recipe, IRecipeSlotsView recipeSlotsView,
                           double mouseX, double mouseY) {
        if (inside(mouseX, mouseY, PREVIEW_LEFT, PREVIEW_TOP, PREVIEW_RIGHT, PREVIEW_BOTTOM)) {
            tooltip.add(Component.literal("Cyclotron Forge Assembly"));
            tooltip.add(Component.literal(recipe.getCoilLength() + " coil segments (excluding caps)"));
        }
    }

    private static boolean inside(double x, double y, int left, int top, int right, int bottom) {
        return x >= left && x < right && y >= top && y < bottom;
    }
}
