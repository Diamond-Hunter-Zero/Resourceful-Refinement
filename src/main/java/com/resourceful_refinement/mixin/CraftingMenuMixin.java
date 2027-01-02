package com.resourceful_refinement.mixin;

import com.resourceful_refinement.content.research.ResearchCraftingGate;
import com.resourceful_refinement.content.research.ResearchRecipeGate;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Optional;

/** Shows whether research locks the recipe in a crafting table or the player's inventory, which both update through here. */
@Mixin(CraftingMenu.class)
public abstract class CraftingMenuMixin {
    @Inject(method = "slotChangedCraftingGrid", at = @At("TAIL"))
    private static void resourceful_refinement$showResearchLock(AbstractContainerMenu menu, Level level, Player player, CraftingContainer grid,
                                                                ResultContainer result, @Nullable RecipeHolder<CraftingRecipe> recipe, CallbackInfo ci) {
        if (!(player instanceof ServerPlayer server)) return;
        // The recipe that was used last stays set once nothing matches
        RecipeHolder<?> used = result.isEmpty() ? null : result.getRecipeUsed();
        ResearchCraftingGate.show(server, menu.containerId, used == null ? Optional.empty() : ResearchRecipeGate.findPlayerLock(server, used.id()));
    }
}
