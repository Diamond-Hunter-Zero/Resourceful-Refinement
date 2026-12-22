package com.resourceful_refinement.utilities;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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

    /**
     * Like {@link #drop}, but in front of a controller that may still be standing, so the items don't end up inside the
     * restored structure. Falls back to the controller's own position if the space in front is solid.
     */
    public static void dropInFront(@Nullable Level level, BlockPos controllerPos, Direction front,
                                   IItemHandlerModifiable... inventories) {
        if (level == null || level.isClientSide) return;
        BlockPos frontPos = controllerPos.relative(front);
        boolean blocked = level.getBlockState(frontPos).isCollisionShapeFullBlock(level, frontPos);
        drop(level, blocked ? controllerPos : frontPos, inventories);
    }
}
