package com.resourceful_refinement.content.tesla_coil.recipe;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.resourceful_refinement.ResourcefulRefinementMain;
import com.resourceful_refinement.content.tesla_coil.TeslaCoilBlockEntity;
import com.resourceful_refinement.content.tesla_coil.TeslaCoilHeadModel;
import com.resourceful_refinement.content.tesla_coil.TeslaCoilRenderer;
import com.resourceful_refinement.registry.ModBlocks;
import com.simibubi.create.AllBlocks;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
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
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.Arrays;

/**
 * JEI view of Tesla Coil charging, on {@code textures/gui/jei/jei_tesla_coil_backdrop.png}: charge count top-centre,
 * input and output slots either side, time and reference RPM boxes bottom-left, and a 3D preview in the middle.
 *
 * <p>The preview is a real scene seen through one camera: a depot at the origin with a coil on each side along X,
 * heads facing each other, as they stand in the world. Viewed slightly off-axis, the right coil is the far side of the
 * pair (seen from behind and drawn lower), rather than a mirror image of the left one. The charging bolt is drawn in
 * screen space between the projected head positions, sagging onto the depot, and flickers in time with in-world strikes.
 */
public class TeslaCoilRecipeCategory implements IRecipeCategory<TeslaCoilRecipe> {

    public static final RecipeType<TeslaCoilRecipe> TYPE =
            RecipeType.create(ResourcefulRefinementMain.MOD_ID, "tesla_coil", TeslaCoilRecipe.class);

    private static final ResourceLocation BACKGROUND_TEXTURE = ResourceLocation.fromNamespaceAndPath(
            ResourcefulRefinementMain.MOD_ID, "textures/gui/jei/jei_tesla_coil_backdrop.png");
    private static final ResourceLocation DROP_BOX_TEXTURE = ResourceLocation.fromNamespaceAndPath(
            ResourcefulRefinementMain.MOD_ID, "textures/gui/jei/percentile_drop_box.png");

    private static final int WIDTH = 176;
    private static final int HEIGHT = 82;

    // --- Slots (top-left of the 16x16 item area, 1px inside each frame) ---
    private static final int INPUT_X = 16;
    private static final int OUTPUT_X = 145;
    private static final int SLOT_Y = 32;

    // --- Label boxes (text centre points) ---
    private static final int CHARGE_LABEL_X = 88;
    private static final int CHARGE_LABEL_Y = 10;
    private static final int TIME_LABEL_X = 32;
    private static final int TIME_LABEL_Y = 57;
    private static final int RPM_LABEL_X = 28;
    private static final int RPM_LABEL_Y = 71;

    // --- Percentile drop box, centred under the output slot ---
    private static final int DROP_BOX_WIDTH = 24;
    private static final int DROP_BOX_HEIGHT = 10;
    private static final int DROP_BOX_OFFSET_Y = 19;

    // --- Preview camera ---
    private static final float PREVIEW_CENTRE_X = 88;
    private static final float PREVIEW_CENTRE_Y = 42;
    private static final float PREVIEW_SCALE = 22F; // px per block
    private static final float PREVIEW_PITCH = 25F;
    /** Slightly off the X axis, so the right coil sits nearer the camera and lower on screen. */
    private static final float PREVIEW_YAW = 335F;
    /** Height of the bolt's lowest point above the depot's base: just above its item. */
    private static final float BOLT_SAG_HEIGHT = 0.95F;
    /** Coil block centres sit this far either side of the depot's centre (1 = touching). */
    private static final float COIL_SPACING = 1.2F;
    /** Coils are raised by this much, and the depot lowered by DEPOT_DROP, to open up the gap for the bolt. */
    private static final float COIL_RAISE = 0.3F;
    private static final float DEPOT_DROP = 0.3F;

    private static final float LABEL_SCALE = 0.75F;
    private static final int LIGHT_GREY = 0xFFF5F5F5;
    private static final int BOLT_GLOW = 0x704C6CFF;
    private static final int BOLT_CORE = 0xFFE8F4FF;

    private final IDrawable background;
    private final IDrawable dropBox;
    private final IDrawable icon;
    private TeslaCoilHeadModel coilModel;

    public TeslaCoilRecipeCategory(IGuiHelper guiHelper) {
        this.background = guiHelper.createDrawable(BACKGROUND_TEXTURE, 0, 0, WIDTH, HEIGHT);
        this.dropBox = guiHelper.drawableBuilder(DROP_BOX_TEXTURE, 0, 0, DROP_BOX_WIDTH, DROP_BOX_HEIGHT)
                .setTextureSize(DROP_BOX_WIDTH, DROP_BOX_HEIGHT)
                .build();
        this.icon = guiHelper.createDrawableItemStack(new ItemStack(ModBlocks.TESLA_COIL.get()));
    }

    @Override
    public RecipeType<TeslaCoilRecipe> getRecipeType() { return TYPE; }

    @Override
    public Component getTitle() { return Component.translatable("jei.resourceful_refinement.tesla_coil"); }

    @Override
    public IDrawable getBackground() { return background; }

    @Override
    public IDrawable getIcon() { return icon; }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, TeslaCoilRecipe recipe, IFocusGroup focuses) {
        int count = recipe.getIngredient().count();
        builder.addSlot(RecipeIngredientRole.INPUT, INPUT_X, SLOT_Y)
                .addItemStacks(Arrays.stream(recipe.getIngredient().ingredient().getItems())
                        .map(stack -> stack.copyWithCount(count))
                        .toList());

        builder.addSlot(RecipeIngredientRole.OUTPUT, OUTPUT_X, SLOT_Y)
                .addItemStack(recipe.getResult().getStack());
    }

    @Override
    public void draw(TeslaCoilRecipe recipe, IRecipeSlotsView recipeSlotsView, GuiGraphics guiGraphics, double mouseX, double mouseY) {
        Font font = Minecraft.getInstance().font;

        String charges = recipe.getCharges() == 1 ? "1 charge" : recipe.getCharges() + " charges";
        drawLabel(guiGraphics, font, charges, CHARGE_LABEL_X, CHARGE_LABEL_Y, 54, LIGHT_GREY);
        drawLabel(guiGraphics, font, String.format("%.1fs", recipe.getProcessingDuration() / 20f),
                TIME_LABEL_X, TIME_LABEL_Y, 34, LIGHT_GREY);
        drawLabel(guiGraphics, font, "@ " + (int) TeslaCoilBlockEntity.CHARGE_REFERENCE_RPM + " RPM",
                RPM_LABEL_X, RPM_LABEL_Y, 44, LIGHT_GREY);

        float chance = recipe.getResult().getChance();
        if (chance < 1.0F) {
            int boxX = OUTPUT_X + 8 - DROP_BOX_WIDTH / 2;
            int boxY = SLOT_Y + DROP_BOX_OFFSET_Y;
            dropBox.draw(guiGraphics, boxX, boxY);
            float percent = chance * 100;
            String text = (percent == Math.round(percent) ? String.valueOf(Math.round(percent)) : String.format("%.1f", percent)) + "%";
            drawLabel(guiGraphics, font, text, boxX + DROP_BOX_WIDTH / 2F, boxY + DROP_BOX_HEIGHT / 2F - 1,
                    DROP_BOX_WIDTH - 2, LIGHT_GREY);
        }

        renderPreview(guiGraphics);
        drawBolt(guiGraphics, recipe);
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

    // -------------------------------------------------------------------------
    // Preview
    // -------------------------------------------------------------------------

    /** Camera transform from world space (depot block at the origin) to category-local screen space. */
    private static void applyCamera(PoseStack pose) {
        pose.translate(PREVIEW_CENTRE_X, PREVIEW_CENTRE_Y, 100);
        pose.scale(PREVIEW_SCALE, -PREVIEW_SCALE, PREVIEW_SCALE);
        pose.mulPose(Axis.XP.rotationDegrees(PREVIEW_PITCH));
        pose.mulPose(Axis.YP.rotationDegrees(PREVIEW_YAW));
        pose.translate(-0.5, -0.5, -0.5);
    }

    /** Projects a world-space point through {@link #applyCamera} to category-local screen coordinates. */
    private static Vector3f project(float x, float y, float z) {
        PoseStack camera = new PoseStack();
        applyCamera(camera);
        Matrix4f matrix = camera.last().pose();
        return matrix.transformPosition(x, y, z, new Vector3f());
    }

    private void renderPreview(GuiGraphics guiGraphics) {
        if (coilModel == null) {
            coilModel = new TeslaCoilHeadModel(Minecraft.getInstance().getEntityModels().bakeLayer(TeslaCoilHeadModel.LAYER_LOCATION));
        }
        int light = LightTexture.FULL_BRIGHT;
        int overlay = OverlayTexture.NO_OVERLAY;
        MultiBufferSource.BufferSource buffers = guiGraphics.bufferSource();

        PoseStack pose = guiGraphics.pose();
        pose.pushPose();
        applyCamera(pose);

        pose.pushPose();
        pose.translate(0, -DEPOT_DROP, 0);
        Minecraft.getInstance().getBlockRenderer().renderSingleBlock(AllBlocks.DEPOT.getDefaultState(), pose, buffers, light, overlay);
        pose.popPose();
        // Spin as kinetic blocks do at the charging reference speed (Create: speed * 3/10 degrees per tick)
        Minecraft minecraft = Minecraft.getInstance();
        float ticks = minecraft.level != null
                ? minecraft.level.getGameTime() + minecraft.getTimer().getGameTimeDeltaPartialTick(true)
                : System.currentTimeMillis() / 50F;
        float angle = (float) Math.toRadians((ticks * TeslaCoilBlockEntity.CHARGE_REFERENCE_RPM * 0.25F * 3F / 10F) % 360F);
        renderCoil(pose, buffers, -COIL_SPACING, Direction.EAST, angle, light, overlay);
        renderCoil(pose, buffers, COIL_SPACING, Direction.WEST, angle, light, overlay);

        buffers.endBatch();
        pose.popPose();
    }

    /** One coil offset x blocks from the depot (raised by COIL_RAISE), head towards {@code facing}, oriented as TeslaCoilRenderer does. */
    private void renderCoil(PoseStack pose, MultiBufferSource buffers, float x, Direction facing, float angle,
                            int light, int overlay) {
        pose.pushPose();
        pose.translate(x, COIL_RAISE, 0);
        pose.translate(0.5, 0.5, 0.5);
        pose.mulPose(facing.getRotation());
        // Positive-axis angle, flipped for negative facings since the spin is about FACING itself (as in TeslaCoilRenderer)
        pose.mulPose(Axis.YP.rotation(angle * facing.getAxisDirection().getStep()));
        pose.translate(0.0, 1.0, 0.0);
        pose.scale(1.0F, -1.0F, -1.0F);
        coilModel.render(pose, buffers.getBuffer(RenderType.entityCutout(TeslaCoilRenderer.TEXTURE)), light, overlay);
        pose.popPose();
    }

    /**
     * Jagged bolt between the two projected head centres, sagging (a parabola) down to just above the depot's item.
     * On during each strike and off during the pause, timed as at {@link TeslaCoilBlockEntity#CHARGE_REFERENCE_RPM}.
     */
    private static void drawBolt(GuiGraphics guiGraphics, TeslaCoilRecipe recipe) {
        Minecraft minecraft = Minecraft.getInstance();
        long ticks = minecraft.level != null ? minecraft.level.getGameTime() : System.currentTimeMillis() / 50L;
        int cycle = TeslaCoilBlockEntity.CHARGE_STRIKE_TICKS + TeslaCoilBlockEntity.CHARGE_PAUSE_TICKS;
        long elapsed = ticks % ((long) recipe.getProcessingDuration() + TeslaCoilBlockEntity.CHARGE_PAUSE_TICKS);
        if (elapsed % cycle >= TeslaCoilBlockEntity.CHARGE_STRIKE_TICKS) {
            return;
        }

        float headOffset = (float) TeslaCoilBlockEntity.HEAD_CENTRE_OFFSET;
        float headY = 0.5F + COIL_RAISE;
        Vector3f from = project(0.5F - COIL_SPACING + headOffset, headY, 0.5F);
        Vector3f to = project(0.5F + COIL_SPACING - headOffset, headY, 0.5F);
        Vector3f sagPoint = project(0.5F, BOLT_SAG_HEIGHT - DEPOT_DROP, 0.5F);
        float midY = (from.y + to.y) / 2F;
        float sag = sagPoint.y - midY;

        // Re-strike the shape every couple of ticks
        RandomSource random = RandomSource.create(ticks / 2L * 31L + recipe.getCharges());
        int left = Math.round(from.x);
        int right = Math.round(to.x);
        int previousY = Math.round(from.y);
        for (int x = left; x <= right; x += 2) {
            float t = (x - left) / (float) Math.max(1, right - left);
            float u = t * 2.0F - 1.0F;
            int y = Math.round(from.y + (to.y - from.y) * t + sag * (1.0F - u * u));
            if (x > left && x < right - 1) {
                y += random.nextInt(3) - 1;
            }
            int top = Math.min(previousY, y);
            int bottom = Math.max(previousY, y) + 1;
            guiGraphics.fill(x - 1, top - 1, x + 2, bottom + 1, 300, BOLT_GLOW);
            guiGraphics.fill(x, top, x + 1, bottom, 300, BOLT_CORE);
            guiGraphics.fill(x + 1, y, x + 2, y + 1, 300, BOLT_CORE);
            previousY = y;
        }
    }
}
