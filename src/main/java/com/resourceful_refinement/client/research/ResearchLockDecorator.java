package com.resourceful_refinement.client.research;

import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.recipe.category.extensions.IRecipeCategoryDecorator;
import mezz.jei.api.registration.IAdvancedRegistration;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.RecipeHolder;

import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Puts a lock in the corner of JEI recipes that are locked by research, with a tooltip saying which.
 *
 * @param ids      finds the ID of recipes that JEI was given without one
 * @param byPlayer whether the player makes these recipes, rather than a machine
 */
public record ResearchLockDecorator<T>(Map<Object, ResourceLocation> ids, boolean byPlayer) implements IRecipeCategoryDecorator<T> {
    private static final int SIZE = 16;

    /** JEI runs this again whenever recipes reload. */
    public static void add(IAdvancedRegistration registration, boolean byPlayer, RecipeType<?>... types) {
        Map<Object, ResourceLocation> ids = new IdentityHashMap<>();
        for (RecipeHolder<?> recipe : Minecraft.getInstance().level.getRecipeManager().getRecipes()) ids.put(recipe.value(), recipe.id());
        for (RecipeType<?> type : types) add(registration, type, ids, byPlayer);
    }

    private static <T> void add(IAdvancedRegistration registration, RecipeType<T> type, Map<Object, ResourceLocation> ids, boolean byPlayer) {
        registration.addRecipeCategoryDecorator(type, new ResearchLockDecorator<>(ids, byPlayer));
    }

    private Optional<ResourceLocation> findLock(T recipe) {
        ResourceLocation id = recipe instanceof RecipeHolder<?> holder ? holder.id() : ids.get(recipe);
        return id == null ? Optional.empty() : ClientResearchData.findLock(id, byPlayer);
    }

    @Override
    public void draw(T recipe, IRecipeCategory<T> category, IRecipeSlotsView slots, GuiGraphics graphics, double mouseX, double mouseY) {
        if (findLock(recipe).isEmpty()) return;
        graphics.pose().pushPose();
        graphics.pose().translate(0, 0, 200);
        ResearchLockDisplay.drawIcon(graphics, category.getWidth() - SIZE, category.getHeight() - SIZE, SIZE);
        graphics.pose().popPose();
    }

    @Override
    public void decorateTooltips(ITooltipBuilder tooltip, T recipe, IRecipeCategory<T> category, IRecipeSlotsView slots, double mouseX, double mouseY) {
        if (!ResearchGui.isInside(mouseX, mouseY, category.getWidth() - SIZE, category.getHeight() - SIZE, SIZE, SIZE)) return;
        findLock(recipe).ifPresent(node -> tooltip.addAll(ResearchLockDisplay.describe(node)));
    }
}
