package com.resourceful_refinement.content.buildable.assembly;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;

/** Keeps a machine's fluids in its frame while it is being rebuilt. */
public final class TankRemains {
    private TankRemains() {}

    public static void save(CompoundTag state, String key, FluidTank tank, HolderLookup.Provider registries) {
        if (!tank.isEmpty()) state.put(key, tank.getFluid().save(registries));
    }

    /** Set the tank's new capacity first. Fluid that no longer fits is lost. */
    public static void restore(CompoundTag state, String key, FluidTank tank, HolderLookup.Provider registries) {
        FluidStack fluid = FluidStack.parseOptional(registries, state.getCompound(key));
        if (!fluid.isEmpty()) tank.setFluid(fluid.copyWithAmount(Math.min(fluid.getAmount(), tank.getCapacity())));
    }
}
