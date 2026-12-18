package com.resourceful_refinement.content.refinery;

import com.resourceful_refinement.mixin.PackagerBlockEntityInvoker;
import com.resourceful_refinement.registry.ModBlocks;
import com.simibubi.create.api.packager.unpacking.UnpackingHandler;
import com.simibubi.create.content.logistics.packager.InventorySummary;
import com.simibubi.create.content.logistics.packager.PackagerBlockEntity;
import com.simibubi.create.content.logistics.stockTicker.PackageOrderWithCrafts;
import net.createmod.catnip.math.BlockFace;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Connects the Fluid Refinery to Create's Packagers and Factory Gauges.
 * <p>
 * Item inputs are an ordinary inventory, so gauges read them natively. Fuel is turned into burn time on insertion
 * and never sits in a slot, so gauges get their reading from {@link RefineryAccessPortBlockEntity#getAutomatedFuelStock}
 * (through {@code FactoryPanelBehaviourMixin}) rather than from fake stacks, which the rest of the network would see.
 */
public final class RefineryLogistics {
    private RefineryLogistics() {}

    public static void register() {
        UnpackingHandler.REGISTRY.register(ModBlocks.REFINERY_PROXY.get(), RefineryLogistics::unpack);
    }

    /** The refinery whose fuel input this packager faces, or null when it faces anything else. */
    public static @Nullable RefineryAccessPortBlockEntity findFuelTarget(PackagerBlockEntity packager) {
        Level level = packager.getLevel();
        if (level == null) return null;
        BlockFace face = packager.targetInventory.getTarget().getOpposite();
        if (!level.isLoaded(face.getPos())) return null;
        if (!(level.getBlockEntity(face.getPos()) instanceof RefineryProxyBlockEntity proxy)) return null;
        RefineryAccessPortBlockEntity refinery = proxy.getController(level);
        return refinery != null && refinery.isFuelInput(proxy.getDx(), proxy.getDy(), proxy.getDz(), face.getFace())
                ? refinery : null;
    }

    /**
     * Takes a package whole or not at all. Create's default handler misjudges both refinery inputs: it assumes the fuel
     * input can hold a full stack, and that both item slots can hold the same item. It would void what doesn't fit.
     */
    private static boolean unpack(Level level, BlockPos pos, BlockState state, Direction side, List<ItemStack> items,
                                  @Nullable PackageOrderWithCrafts orderContext, boolean simulate) {
        if (!(level.getBlockEntity(pos) instanceof RefineryProxyBlockEntity proxy)) return false;
        RefineryAccessPortBlockEntity refinery = proxy.getController(level);
        if (refinery == null) return false;

        if (refinery.isFuelInput(proxy.getDx(), proxy.getDy(), proxy.getDz(), side)) {
            if (!refinery.insertFuelPackage(items, simulate)) return false;
            if (!simulate) reportArrivals(level, pos.relative(side), items);
            return true;
        }
        if (refinery.isItemInput(proxy.getDx(), proxy.getDy(), proxy.getDz(), side)) {
            return refinery.insertItemPackage(items, simulate);
        }
        return false;
    }

    /**
     * Gauges count ordered items as "promised" until the packager sees them arrive in its inventory. Fuel is never
     * visible there, so report it by hand; otherwise the promise never clears and the gauge never orders again.
     */
    private static void reportArrivals(Level level, BlockPos packagerPos, List<ItemStack> items) {
        if (!(level.getBlockEntity(packagerPos) instanceof PackagerBlockEntity packager)) return;
        InventorySummary arrived = new InventorySummary();
        arrived.addAllItemStacks(items);
        ((PackagerBlockEntityInvoker) packager).resourceful_refinement$submitNewArrivals(new InventorySummary(), arrived);
    }
}
