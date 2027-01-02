package com.resourceful_refinement.mixin;

import com.resourceful_refinement.content.research.ResearchCraftingGate;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.CrafterMenu;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.ResultContainer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Optional;

/** Shows whether research locks the recipe in a Crafter. {@link CrafterBlockMixin} is what stops it. */
@Mixin(CrafterMenu.class)
public abstract class CrafterMenuMixin {
    @Shadow
    @Final
    private ResultContainer resultContainer;

    @Shadow
    @Final
    private Player player;

    @Shadow
    @Final
    private CraftingContainer container;

    @Inject(method = "refreshRecipeResult", at = @At("TAIL"))
    private void resourceful_refinement$showResearchLock(CallbackInfo ci) {
        if (!(player instanceof ServerPlayer server)) return;
        ResearchCraftingGate.show(server, ((AbstractContainerMenu) (Object) this).containerId,
                resultContainer.isEmpty() ? ResearchCraftingGate.findLock(server, container, false) : Optional.empty());
    }
}
