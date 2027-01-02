package com.resourceful_refinement.mixin;

import com.resourceful_refinement.content.research.ResearchRecipeGate;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.CrafterBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Optional;

/** Keeps a Crafter from finding recipes that research locks, both when it fires and for its menu. */
@Mixin(CrafterBlock.class)
public abstract class CrafterBlockMixin {
    @Inject(method = "getPotentialResults", at = @At("RETURN"), cancellable = true)
    private static void resourceful_refinement$filterLockedResearchRecipes(Level level, CraftingInput input,
            CallbackInfoReturnable<Optional<RecipeHolder<CraftingRecipe>>> cir) {
        Optional<RecipeHolder<CraftingRecipe>> recipe = cir.getReturnValue();
        if (recipe.isPresent() && !ResearchRecipeGate.canUseServerRecipe(level, recipe.get())) {
            cir.setReturnValue(Optional.empty());
        }
    }
}
