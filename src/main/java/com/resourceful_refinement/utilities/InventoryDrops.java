package com.resourceful_refinement.utilities;

import net.minecraft.core.BlockPos;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.items.IItemHandlerModifiable;
import org.jetbrains.annotations.Nullable;

/** Drops machine inventories into the world as item entities. */
public final class InventoryDrops {
    private InventoryDrops() {}

    /** Empties the inventories and drops their contents at {@code pos}. Does nothing on the client. */
    public static void drop(@Nullable Level level, BlockPos pos, IItemHandlerModifiable... inventories) {
        if (level == null || level.isClientSide) return;
        for (IItemHandlerModifiable inventory : inventories) {
            for (int slot = 0; slot < inventory.getSlots(); slot++) {
                ItemStack stack = inventory.getStackInSlot(slot);
                if (stack.isEmpty()) continue;
                // Empty the slot first, so nothing can drop the same stack twice
                inventory.setStackInSlot(slot, ItemStack.EMPTY);
                Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), stack);
            }
        }
    }
}
