package com.resourceful_refinement.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.resourceful_refinement.content.research.MechanicalCrafterResearch;
import com.simibubi.create.content.kinetics.crafter.RecipeGridHandler;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.Optional;

/** Hides recipes that research locks from Mechanical Crafters, both regular crafting ones and their own. */
@Mixin(value = RecipeGridHandler.class, remap = false)
public abstract class RecipeGridHandlerMixin {
    @ModifyExpressionValue(method = "tryToApplyRecipe", at = {
            @At(value = "INVOKE", target = "Ljava/util/Optional;filter(Ljava/util/function/Predicate;)Ljava/util/Optional;"),
            @At(value = "INVOKE", target = "Lcom/simibubi/create/AllRecipeTypes;find(Lnet/minecraft/world/item/crafting/RecipeInput;Lnet/minecraft/world/level/Level;)Ljava/util/Optional;")})
    private static Optional<RecipeHolder<?>> resourceful_refinement$hideLockedRecipe(Optional<RecipeHolder<?>> recipe, @Local(argsOnly = true) Level level) {
        return MechanicalCrafterResearch.filter(level, recipe);
    }
}
