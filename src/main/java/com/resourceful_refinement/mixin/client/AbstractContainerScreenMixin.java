package com.resourceful_refinement.mixin.client;

import com.resourceful_refinement.client.research.ClientResearchData;
import com.resourceful_refinement.client.research.ResearchLockDisplay;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.CrafterMenu;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Shows that research locks the recipe in a crafting grid. The server only reports locks for menus that have one. */
@Mixin(AbstractContainerScreen.class)
public abstract class AbstractContainerScreenMixin {
    /** Where a Crafter shows its result, as its first nine slots are the grid. Other menus have it first. */
    private static final int CRAFTER_RESULT = 45;

    @Shadow
    @Final
    protected AbstractContainerMenu menu;

    @Shadow
    protected int leftPos;

    @Shadow
    protected int topPos;

    @Inject(method = "render", at = @At("TAIL"))
    private void resourceful_refinement$showResearchLock(GuiGraphics graphics, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        ClientResearchData.craftingLock(menu.containerId).ifPresent(node -> {
            Slot result = menu.getSlot(menu instanceof CrafterMenu ? CRAFTER_RESULT : 0);
            ResearchLockDisplay.drawBelowSlot(graphics, leftPos + result.x, topPos + result.y, mouseX, mouseY, node);
        });
    }

    @Inject(method = "removed", at = @At("TAIL"))
    private void resourceful_refinement$clearResearchLock(CallbackInfo ci) {
        ClientResearchData.clearCraftingLock(menu.containerId);
    }
}
