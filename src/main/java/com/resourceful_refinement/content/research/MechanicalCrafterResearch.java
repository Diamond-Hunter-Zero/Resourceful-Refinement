package com.resourceful_refinement.content.research;

import com.simibubi.create.content.kinetics.crafter.MechanicalCrafterBlockEntity;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;
import java.util.function.Supplier;

/** Applies recipe locks to Create's Mechanical Crafter, which looks recipes up without knowing which crafter is asking. */
public final class MechanicalCrafterResearch {
    /** Crafters drop what they couldn't craft, so the lock stays up long enough to be noticed. */
    private static final int LOCK_DURATION = 100;

    /** The recipe hidden during the current lookup. Only used on the server thread. */
    private static @Nullable ResourceLocation hidden;

    private MechanicalCrafterResearch() {}

    /** Runs a crafter's recipe lookup, showing a lock on it if a locked recipe is why it found nothing. */
    public static ItemStack apply(MechanicalCrafterBlockEntity crafter, Supplier<ItemStack> lookup) {
        if (crafter.getLevel().isClientSide) return lookup.get();
        hidden = null;
        ItemStack result = lookup.get();
        if (result == null && hidden != null) ResearchLockIndicator.show(crafter, hidden, LOCK_DURATION);
        return result;
    }

    public static Optional<RecipeHolder<?>> filter(Level level, Optional<RecipeHolder<?>> recipe) {
        if (recipe.isEmpty() || ResearchRecipeGate.canUseServerRecipe(level, recipe.get())) return recipe;
        hidden = recipe.get().id();
        return Optional.empty();
    }
}
