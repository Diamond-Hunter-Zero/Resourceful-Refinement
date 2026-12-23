package com.resourceful_refinement.content.buildable.assembly;

import com.resourceful_refinement.content.buildable.BuildableContext;
import com.resourceful_refinement.content.buildable.BuildableInstance;
import com.resourceful_refinement.content.buildable.layout.BuildableCell;
import com.resourceful_refinement.content.buildable.layout.CellKind;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.crafting.SizedIngredient;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.Function;

/** Machines built before v0.5 have no record of their cost, so it is worked out from the blocks they were built from. */
public final class LegacyMachines {
    private LegacyMachines() {}

    /**
     * @param replaced the block a proxy took the place of, or null or air if that isn't known. Unknown blocks count as
     *                 whatever the buildable's cost still calls for. Known ones are returned exactly, even if the cost
     *                 calls for something slightly different.
     */
    public static BuildableInstance describe(BuildableContext context, Function<BlockPos, @Nullable BlockState> replaced) {
        BuildableInstance instance = BuildableInstance.create(context.definition(), context.size(), context.front());
        boolean allKnown = true;
        for (BuildableCell cell : context.solidCells()) {
            BlockPos pos = context.worldPos(cell);
            BlockState state = cell.kind() == CellKind.CONTROLLER ? context.definition().assembler().controllerState(context) : replaced.apply(pos);
            if (state == null || state.isAir()) allKnown = false;
            else instance.ledger().add(itemFor(context, pos, state));
        }
        List<SizedIngredient> requirements = instance.requirements(context.level().getRecipeManager());
        if (!allKnown && requirements != null) instance.ledger().fillMissing(requirements);
        return instance;
    }

    /** Some blocks have a different item for each state. A Blaze Burner without a blaze is one. */
    private static ItemStack itemFor(BuildableContext context, BlockPos pos, BlockState state) {
        return state.getBlock().getCloneItemStack(state, null, context.level(), pos, null);
    }
}
