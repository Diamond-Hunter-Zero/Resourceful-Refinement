package com.resourceful_refinement.content.packager;

import com.resourceful_refinement.registry.ModBlocks;
import com.simibubi.create.api.packager.unpacking.UnpackingHandler;
import com.simibubi.create.content.logistics.stockTicker.PackageOrderWithCrafts;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Unpacks packages onto our depot-style blocks. A depot takes a single insert and then nothing until it is cleared,
 * but Create's default handler assumes a second stack of the same item will merge with the first, and voids it.
 * Here the stacks are merged before inserting, and a package that isn't one full insert is refused.
 */
public final class DepotUnpacking {
    private DepotUnpacking() {}

    public static void register() {
        UnpackingHandler.REGISTRY.register(ModBlocks.CASTING_DEPOT.get(), DepotUnpacking::unpack);
        UnpackingHandler.REGISTRY.register(ModBlocks.REMOTE_ENTANGLER_DEPOT.get(), DepotUnpacking::unpack);
    }

    private static boolean unpack(Level level, BlockPos pos, BlockState state, Direction side, List<ItemStack> items,
                                  @Nullable PackageOrderWithCrafts orderContext, boolean simulate) {
        IItemHandler depot = level.getCapability(Capabilities.ItemHandler.BLOCK, pos, state, null, side);
        if (depot == null || items.isEmpty()) return false;

        ItemStack first = items.get(0);
        int count = 0;
        for (ItemStack stack : items) {
            if (!ItemStack.isSameItemSameComponents(stack, first)) return false;
            count += stack.getCount();
        }
        if (count > first.getMaxStackSize()) return false;

        ItemStack merged = first.copyWithCount(count);
        if (!depot.insertItem(0, merged, true).isEmpty()) return false;
        if (!simulate) depot.insertItem(0, merged, false);
        return true;
    }
}
