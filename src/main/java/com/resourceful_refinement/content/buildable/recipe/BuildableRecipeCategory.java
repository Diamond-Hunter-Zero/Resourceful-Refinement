package com.resourceful_refinement.content.buildable.recipe;

import com.resourceful_refinement.ResourcefulRefinementMain;
import com.resourceful_refinement.content.buildable.BuildAxis;
import com.resourceful_refinement.content.buildable.BuildableDefinition;
import com.resourceful_refinement.content.buildable.BuildablePlacement;
import com.resourceful_refinement.content.buildable.client.MachineMiniature;
import com.resourceful_refinement.content.buildable.client.SizeText;
import com.resourceful_refinement.registry.ModBuildables;
import com.resourceful_refinement.registry.ModItems;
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
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.crafting.SizedIngredient;

import java.util.Arrays;
import java.util.List;

/** What each buildable costs: everything the smallest size needs, then what each step up in size adds. */
public class BuildableRecipeCategory implements IRecipeCategory<BuildableRecipe> {
    public static final RecipeType<BuildableRecipe> TYPE = RecipeType.create(ResourcefulRefinementMain.MOD_ID, "buildable", BuildableRecipe.class);

    private static final int WIDTH = 176, HEIGHT = 118;
    private static final int MACHINE_SIZE = 64, MACHINE_X = 36, MACHINE_Y = 62;
    private static final int COSTS_X = 78, SLOT = 18, COLUMNS = 5;
    private static final int COST_LABEL_Y = 24, COST_Y = 35, EXTRA_LABEL_Y = 76, EXTRA_Y = 87;
    private static final int DARK_GREY = 0xFF404040, GREY = 0xFF707070;

    private final IDrawable icon;

    public BuildableRecipeCategory(IGuiHelper guiHelper) {
        this.icon = guiHelper.createDrawableItemStack(new ItemStack(ModItems.BUILD_TOOL.get()));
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
        return HEIGHT;
    }

    // -------------------------------------------------------------------------
    // Slots
    // -------------------------------------------------------------------------
    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, BuildableRecipe recipe, IFocusGroup focuses) {
        addSlots(builder, recipe.requirements(recipe.buildable().sizing().min()), COST_Y);
        addSlots(builder, recipe.perUnit(), EXTRA_Y);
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
        graphics.drawString(font, definition.displayName(), 4, 2, DARK_GREY, false);
        for (BuildAxis axis : definition.sizing().resizableAxes()) {
            BuildablePlacement smallest = new BuildablePlacement(definition, definition.sizing().min(), Direction.NORTH, BlockPos.ZERO);
            BuildablePlacement largest = smallest.resized(definition.sizing().max());
            graphics.drawString(font, text("sizes", SizeText.name(smallest, axis), SizeText.value(smallest, axis), SizeText.value(largest, axis)), 4, 13, GREY, false);
        }
        if (definition.site().isRestrictive()) graphics.drawString(font, definition.site().requirement(), 4, HEIGHT - 10, GREY, false);

        boolean resizable = !recipe.perUnit().isEmpty();
        graphics.drawString(font, text(resizable ? "smallest" : "parts"), COSTS_X, COST_LABEL_Y, GREY, false);
        if (resizable) {
            Component unit = Component.translatableWithFallback(Util.makeDescriptionId("buildable", ModBuildables.REGISTRY.getKey(definition)) + ".unit", "unit");
            graphics.drawString(font, text("extra", unit), COSTS_X, EXTRA_LABEL_Y, GREY, false);
        }

        graphics.pose().pushPose();
        graphics.pose().translate(MACHINE_X, MACHINE_Y, 0);
        MachineMiniature.draw(graphics, definition, definition.sizing().min(), MACHINE_SIZE);
        graphics.pose().popPose();
    }

    private static Component text(String key, Object... values) {
        return Component.translatable("gui.resourceful_refinement.jei.buildable." + key, values);
    }
}
