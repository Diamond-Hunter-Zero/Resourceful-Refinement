package com.resourceful_refinement.api.assembly;

import com.resourceful_refinement.utilities.heating.ExtendedHeatCondition;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;

/**
 * What a machine offers to do to a block. Machines offer what they hold even if it is empty or too little, so that the
 * block can decide whether to wait for more.
 */
public sealed interface AssemblyOperation {
    /** The side of the block that the machine works on. */
    Direction side();

    record Press(Direction side) implements AssemblyOperation {}

    record Saw(Direction side) implements AssemblyOperation {}

    record Fill(Direction side, FluidStack fluid) implements AssemblyOperation {}

    record Deploy(Direction side, ItemStack item) implements AssemblyOperation {}

    /** @param medium used along with the stamp, unless a fluid is used instead */
    record Stamp(Direction side, ItemStack stamp, ItemStack medium, FluidStack fluid) implements AssemblyOperation {}

    /** @param heat {@code NONE} if the machine is neither hot nor cold */
    record Heat(Direction side, ExtendedHeatCondition heat) implements AssemblyOperation {}

    /** A pair of Tesla Coils, on opposite sides of the block. */
    record Charge(Direction side) implements AssemblyOperation {}
}
