package com.resourceful_refinement.content.block_assembly.recipe;

import com.resourceful_refinement.ResourcefulRefinementMain;
import com.resourceful_refinement.registry.ModBlocks;
import com.resourceful_refinement.utilities.recipe.JeiFluidSlots;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.IRecipeSlotBuilder;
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
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.crafting.SizedIngredient;
import net.neoforged.neoforge.fluids.crafting.SizedFluidIngredient;

import java.util.Arrays;
import java.util.List;

/** The input and result, above the machines in the order they are needed. Each machine has what it uses below it. */
public class BlockAssemblyRecipeCategory implements IRecipeCategory<BlockAssemblyRecipe> {
    public static final RecipeType<BlockAssemblyRecipe> TYPE = RecipeType.create(ResourcefulRefinementMain.MOD_ID, "block_assembly", BlockAssemblyRecipe.class);

    private static final int WIDTH = 168, COLUMNS = 7, COLUMN = 24, SLOT = 18;
    private static final int TOP = 2, INPUT_X = 50, ARROW_X = 73, RESULT_X = 103, LOOPS_X = 126;
    private static final int STEPS_Y = 28, ROW = 3 * SLOT + 4;
    private static final int DARK_GREY = 0xFF404040;

    private final IDrawable icon, arrow;
    private final int height;

    /** @param recipes everything that will be shown, as every page is as tall as the longest one needs */
    public BlockAssemblyRecipeCategory(IGuiHelper guiHelper, List<BlockAssemblyRecipe> recipes) {
        icon = guiHelper.createDrawableItemStack(new ItemStack(ModBlocks.CONVEYOR_BELT.get()));
        arrow = guiHelper.getRecipeArrow();
        int mostSteps = recipes.stream().mapToInt(recipe -> recipe.steps().size()).max().orElse(1);
        height = STEPS_Y + ROW * Mth.positiveCeilDiv(mostSteps, COLUMNS);
    }

    @Override
    public RecipeType<BlockAssemblyRecipe> getRecipeType() {
        return TYPE;
    }

    @Override
    public Component getTitle() {
        return Component.translatable("jei.resourceful_refinement.block_assembly");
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

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, BlockAssemblyRecipe recipe, IFocusGroup focuses) {
        builder.addSlot(RecipeIngredientRole.INPUT, INPUT_X, TOP).setStandardSlotBackground()
                .addItemStacks(recipe.input().stream().map(Holder::value).map(ItemStack::new).toList());
        builder.addSlot(RecipeIngredientRole.OUTPUT, RESULT_X, TOP).setStandardSlotBackground().addItemStack(new ItemStack(recipe.result()));

        List<AssemblyStep> steps = recipe.steps();
        for (int i = 0; i < steps.size(); i++) {
            AssemblyStep step = steps.get(i);
            int x = stepX(i, steps.size()), y = STEPS_Y + i / COLUMNS * ROW;
            Component order = Component.translatable("jei.resourceful_refinement.block_assembly.step", i + 1, step.describe());
            builder.addSlot(RecipeIngredientRole.CATALYST, x, y).addItemStack(step.machine().icon())
                    .addRichTooltipCallback((slot, tooltip) -> tooltip.add(order));
            addSupplies(builder, step, x, y + SLOT + 1);
        }
    }

    private static void addSupplies(IRecipeLayoutBuilder builder, AssemblyStep step, int x, int y) {
        switch (step) {
            case AssemblyStep.Spout spout -> addFluid(builder, spout.fluid(), x, y);
            case AssemblyStep.Deployer deployer -> {
                IRecipeSlotBuilder slot = slot(builder, deployer.keepHeldItem() ? RecipeIngredientRole.CATALYST : RecipeIngredientRole.INPUT, x, y)
                        .addIngredients(deployer.item());
                if (deployer.keepHeldItem()) addNotUsedUp(slot);
            }
            case AssemblyStep.Stamper stamper -> {
                addNotUsedUp(slot(builder, RecipeIngredientRole.CATALYST, x, y).addIngredients(stamper.stamp()));
                stamper.medium().ifPresent(medium -> addItems(builder, medium, x, y + SLOT));
                stamper.fluid().ifPresent(fluid -> addFluid(builder, fluid, x, y + SLOT));
            }
            case AssemblyStep.Press ignored -> {}
            case AssemblyStep.Saw ignored -> {}
            case AssemblyStep.Radiator ignored -> {}
            case AssemblyStep.TeslaCoil ignored -> {}
        }
    }

    private static IRecipeSlotBuilder slot(IRecipeLayoutBuilder builder, RecipeIngredientRole role, int x, int y) {
        return builder.addSlot(role, x, y).setStandardSlotBackground();
    }

    private static void addItems(IRecipeLayoutBuilder builder, SizedIngredient items, int x, int y) {
        slot(builder, RecipeIngredientRole.INPUT, x, y).addItemStacks(Arrays.stream(items.getItems()).toList());
    }

    private static void addFluid(IRecipeLayoutBuilder builder, SizedFluidIngredient fluid, int x, int y) {
        IRecipeSlotBuilder slot = slot(builder, RecipeIngredientRole.INPUT, x, y);
        Arrays.stream(fluid.getFluids()).forEach(stack -> JeiFluidSlots.withVolume(slot, stack.getFluid(), fluid.amount()));
    }

    private static void addNotUsedUp(IRecipeSlotBuilder slot) {
        slot.addRichTooltipCallback((view, tooltip) -> tooltip.add(Component.translatable("jei.resourceful_refinement.block_assembly.not_used_up")));
    }

    /** Centres each row. */
    private static int stepX(int step, int steps) {
        int row = step / COLUMNS, inRow = Math.min(COLUMNS, steps - row * COLUMNS);
        return (WIDTH - inRow * COLUMN) / 2 + (COLUMN - 16) / 2 + step % COLUMNS * COLUMN;
    }

    @Override
    public void draw(BlockAssemblyRecipe recipe, IRecipeSlotsView slots, GuiGraphics graphics, double mouseX, double mouseY) {
        arrow.draw(graphics, ARROW_X, TOP);
        if (recipe.loops() == 1) return;
        Font font = Minecraft.getInstance().font;
        graphics.drawString(font, Component.translatable("jei.resourceful_refinement.block_assembly.loops", recipe.loops()), LOOPS_X, TOP + 4, DARK_GREY, false);
    }
}
