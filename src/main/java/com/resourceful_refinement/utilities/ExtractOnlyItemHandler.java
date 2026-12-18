package com.resourceful_refinement.utilities;

import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * What automation sees of a machine's output: items can be taken but never inserted.
 * The machine itself keeps inserting its products into the wrapped inventory directly.
 */
public record ExtractOnlyItemHandler(IItemHandler inventory) implements IItemHandler {
    @Override public int getSlots() { return inventory.getSlots(); }
    @Override public ItemStack getStackInSlot(int slot) { return inventory.getStackInSlot(slot); }
    @Override public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) { return stack; }
    @Override public ItemStack extractItem(int slot, int amount, boolean simulate) { return inventory.extractItem(slot, amount, simulate); }
    @Override public int getSlotLimit(int slot) { return inventory.getSlotLimit(slot); }
    @Override public boolean isItemValid(int slot, ItemStack stack) { return false; }
}
