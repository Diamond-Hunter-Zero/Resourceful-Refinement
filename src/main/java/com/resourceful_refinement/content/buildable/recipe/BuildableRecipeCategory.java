package com.resourceful_refinement.content.buildable.recipe;

import java.util.function.Function;
import java.util.Set;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import net.minecraft.util.Mth;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.ChatFormatting;
import com.resourceful_refinement.content.buildable.ResizeFunctionality;
import com.resourceful_refinement.ResourcefulRefinementMain;
import com.resourceful_refinement.content.buildable.BuildAxis;
import com.resourceful_refinement.content.buildable.BuildableDefinition;
import com.resourceful_refinement.content.buildable.client.MachineMiniature;
import com.resourceful_refinement.content.buildable.client.SizeText;
import com.resourceful_refinement.registry.ModItems;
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
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.crafting.SizedIngredient;

import java.util.Arrays;
import java.util.List;

/**
 * What each buildable costs, read from its definition and cost recipe: its core, which every size needs, and what each
 * step in size needs on top of that. Artwork positions match {@code textures/gui/jei/jei_buildable_backdrop.png}.
 */
public class BuildableRecipeCategory implements IRecipeCategory<BuildableRecipe> {
    public static final RecipeType<BuildableRecipe> TYPE = RecipeType.create(ResourcefulRefinementMain.MOD_ID, "buildable", BuildableRecipe.class);
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(ResourcefulRefinementMain.MOD_ID, "textures/gui/jei/jei_buildable_backdrop.png");

    private static final int WIDTH = 176, BACKDROP_HEIGHT = 96;
    private static final int TITLE_X = 5, TITLE_Y = 3;
    private static final int MACHINE_X = 33, MACHINE_Y = 43, MACHINE_SIZE = 50;
    private static final int SIZE_PLATE_X = 4, SIZE_PLATE_Y = 82, SIZE_PLATE_WIDTH = 59, PLATE_HEIGHT = 13;
    private static final int COSTS_X = 67, COSTS_Y = 14, SLOT = 18, COLUMNS = 6;
    private static final int PLATE_TO_SLOTS = PLATE_HEIGHT + 1, SECTION_GAP = 4;
    private static final int PLATE_TEXT_X = 14, PLATE_TEXT_Y = 3;
    private static final int SITE_X = 4, SITE_WIDTH = 168, SITE_TEXT_X = 12;
    private static final int DARK_GREY = 0xFF404040, WHITE = 0xFFFFFFFF;

    private final IDrawable background, icon, corePlate, perSizePlate, sitePlate;
    private final int perSizeY, siteY, height;

    /** @param recipes everything that will be shown, as every page is as tall as the largest one needs */
    public BuildableRecipeCategory(IGuiHelper guiHelper, List<BuildableRecipe> recipes) {
        this.icon = guiHelper.createDrawableItemStack(new ItemStack(ModItems.BUILD_TOOL.get()));
        this.corePlate = guiHelper.createDrawable(TEXTURE, 0, 128, 40, PLATE_HEIGHT);
        this.perSizePlate = guiHelper.createDrawable(TEXTURE, 0, 144, 60, PLATE_HEIGHT);
        this.sitePlate = guiHelper.createDrawable(TEXTURE, 0, 160, SITE_WIDTH, PLATE_HEIGHT);

        this.perSizeY = COSTS_Y + PLATE_TO_SLOTS + SLOT * rows(recipes, BuildableRecipe::base) + SECTION_GAP;
        int costsEnd = perSizeY + PLATE_TO_SLOTS + SLOT * rows(recipes, BuildableRecipe::perUnit);
        this.siteY = Math.max(BACKDROP_HEIGHT, costsEnd) + 2;
        boolean anySite = recipes.stream().anyMatch(recipe -> recipe.buildable().site().isRestrictive());
        this.height = siteY + (anySite ? PLATE_HEIGHT + 1 : 0);
        this.background = guiHelper.createDrawable(TEXTURE, 0, 0, WIDTH, BACKDROP_HEIGHT);
    }

    private static int rows(List<BuildableRecipe> recipes, Function<BuildableRecipe, List<SizedIngredient>> cost) {
        return Mth.positiveCeilDiv(recipes.stream().mapToInt(recipe -> cost.apply(recipe).size()).max().orElse(0), COLUMNS);
    }

    @Override
    public RecipeType<BuildableRecipe> getRecipeType() {
        return TYPE;
    }

    @Override
    public Component getTitle() {
        return text("title");
    }

    @Override
    public IDrawable getIcon() {
        return icon;
    }

    @Override
    public int getWidth() {
        return WIDTH;
    }

    @Override
    public int getHeight() {
        return height;
    }

    // -------------------------------------------------------------------------
    // Slots
    // -------------------------------------------------------------------------
    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, BuildableRecipe recipe, IFocusGroup focuses) {
        addSlots(builder, recipe.base(), COSTS_Y + PLATE_TO_SLOTS);
        addSlots(builder, recipe.perUnit(), perSizeY + PLATE_TO_SLOTS);
    }

    private static void addSlots(IRecipeLayoutBuilder builder, List<SizedIngredient> ingredients, int top) {
        for (int i = 0; i < ingredients.size(); i++) {
            SizedIngredient ingredient = ingredients.get(i);
            builder.addSlot(RecipeIngredientRole.INPUT, COSTS_X + 1 + i % COLUMNS * SLOT, top + 1 + i / COLUMNS * SLOT)
                    .setStandardSlotBackground()
                    .addItemStacks(Arrays.stream(ingredient.getItems()).map(stack -> stack.copyWithCount(ingredient.count())).toList());
        }
    }

    // -------------------------------------------------------------------------
    // Drawing
    // -------------------------------------------------------------------------
    @Override
    public void draw(BuildableRecipe recipe, IRecipeSlotsView slots, GuiGraphics graphics, double mouseX, double mouseY) {
        Font font = Minecraft.getInstance().font;
        BuildableDefinition definition = recipe.buildable();
        background.draw(graphics);
        graphics.drawString(font, definition.displayName(), TITLE_X, TITLE_Y, DARK_GREY, false);
        drawFitted(graphics, font, sizeText(definition), SIZE_PLATE_X + SIZE_PLATE_WIDTH / 2, SIZE_PLATE_Y + PLATE_TEXT_Y, SIZE_PLATE_WIDTH - 6);

        drawPlate(graphics, font, corePlate, "core", COSTS_Y);
        if (!recipe.perUnit().isEmpty()) drawPlate(graphics, font, perSizePlate, "per_size", perSizeY);
        if (definition.site().isRestrictive()) {
            sitePlate.draw(graphics, SITE_X, siteY);
            int room = SITE_WIDTH - SITE_TEXT_X - 5;
            Component requirement = definition.site().requirement();
            drawFitted(graphics, font, requirement, SITE_X + SITE_TEXT_X + Math.min(room, font.width(requirement)) / 2, siteY + PLATE_TEXT_Y, room);
        }

        graphics.pose().pushPose();
        graphics.pose().translate(MACHINE_X, MACHINE_Y, 0);
        MachineMiniature.draw(graphics, definition, definition.sizing().min(), MACHINE_SIZE);
        graphics.pose().popPose();
    }

    private static void drawPlate(GuiGraphics graphics, Font font, IDrawable plate, String label, int y) {
        plate.draw(graphics, COSTS_X, y);
        graphics.drawString(font, text(label), COSTS_X + PLATE_TEXT_X, y + PLATE_TEXT_Y, WHITE, true);
    }

    /** Centred. Text that is too long shrinks by whole screen pixels, so that it stays crisp, unless that would make it tiny. */
    private static void drawFitted(GuiGraphics graphics, Font font, Component label, int centreX, int y, int maxWidth) {
        float fit = Math.min(1, maxWidth / (float) font.width(label));
        float pixels = (float) Minecraft.getInstance().getWindow().getGuiScale(), crisp = (float) Math.floor(fit * pixels) / pixels;
        float scale = crisp >= 0.6f ? crisp : fit;
        graphics.pose().pushPose();
        graphics.pose().translate(centreX, y + 4 * (1 - scale), 0);
        graphics.pose().scale(scale, scale, 1);
        graphics.drawString(font, label, -font.width(label) / 2, 0, WHITE, true);
        graphics.pose().popPose();
    }

    /** Such as "Height 3-8". One that can grow in several directions is listed in full in the tooltip. */
    private static Component sizeText(BuildableDefinition definition) {
        Set<BuildAxis> axes = definition.sizing().resizableAxes();
        if (axes.isEmpty()) return text("fixed");
        return axes.size() == 1 ? SizeText.range(definition, axes.iterator().next()) : text("resizable");
    }

    @Override
    public void getTooltip(ITooltipBuilder tooltip, BuildableRecipe recipe, IRecipeSlotsView slots, double mouseX, double mouseY) {
        if (mouseX < SIZE_PLATE_X || mouseX >= SIZE_PLATE_X + SIZE_PLATE_WIDTH || mouseY < COSTS_Y || mouseY >= SIZE_PLATE_Y + PLATE_HEIGHT) return;
        BuildableDefinition definition = recipe.buildable();
        tooltip.add(definition.displayName());
        for (BuildAxis axis : BuildAxis.values()) {
            if (definition.sizing().resizableAxes().contains(axis)) tooltip.add(SizeText.range(definition, axis).copy().withStyle(ChatFormatting.GRAY));
        }
        ResizeFunctionality functionality = definition.resizeFunctionality();
        if (functionality == null) return;
        tooltip.add(text("property", functionality.name(), functionality.format(functionality.base()),
                functionality.format(functionality.valueAt(definition.sizing(), definition.sizing().max()))).copy().withStyle(ChatFormatting.GRAY));
    }

    private static Component text(String key, Object... values) {
        return Component.translatable("gui.resourceful_refinement.jei.buildable." + key, values);
    }
}
