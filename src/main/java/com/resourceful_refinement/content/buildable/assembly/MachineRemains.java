package com.resourceful_refinement.content.buildable.assembly;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * What is left of a machine when it breaks.
 *
 * @param items dropped into the world straight away
 * @param state kept by the frame and handed back when the machine is rebuilt, such as stored fluids
 */
public record MachineRemains(List<ItemStack> items, CompoundTag state) {}
