package com.resourceful_refinement.utilities.recipe;

import mezz.jei.api.gui.builder.IRecipeSlotBuilder;
import net.minecraft.world.level.material.Fluid;

/**
 * JEI fluid slot helper. Gives a slot its recipe volume so JEI's tooltip shows it (e.g. "250 mB", as in
 * Create's categories), while the fluid is still drawn at full slot height regardless of amount.
 */
public final class JeiFluidSlots {

    private JeiFluidSlots() {
    }

    public static IRecipeSlotBuilder withVolume(IRecipeSlotBuilder slot, Fluid fluid, long amount) {
        long volume = Math.max(1, amount);
        return slot.addFluidStack(fluid, volume).setFluidRenderer(volume, false, 16, 16);
    }
}
