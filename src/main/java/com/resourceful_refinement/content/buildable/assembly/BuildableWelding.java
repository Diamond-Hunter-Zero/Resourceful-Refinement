package com.resourceful_refinement.content.buildable.assembly;

import com.resourceful_refinement.content.buildable.BuildableContext;
import com.resourceful_refinement.content.buildable.BuildableInstance;
import com.resourceful_refinement.content.buildable.frame.BuildableFrameCoreBlockEntity;
import com.resourceful_refinement.content.buildable.frame.BuildableLedger;
import com.resourceful_refinement.content.buildable.recipe.BuildableCosts;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.common.crafting.SizedIngredient;

import java.util.List;

/** One weld cycle. Cycles run one at a time on the server thread, so any number of players can share a frame. */
public final class BuildableWelding {
    public enum Result {
        ADDED,
        COMPLETED,
        /** The frame needs items, but not any the player is carrying. */
        NOTHING_TO_ADD,
        /** Every item is supplied, but the frame isn't standing where it needs to. */
        SITE_NOT_MET,
        /** The player hasn't researched what the frame is for. */
        LOCKED,
        /** The definition or its cost recipe no longer exists. */
        UNAVAILABLE
    }

    private BuildableWelding() {}

    /** Adds one item from the player, then completes the frame if nothing is missing. Creative players supply items for free. */
    public static Result weld(BuildableFrameCoreBlockEntity core, Player player) {
        BuildableContext context = core.context();
        BuildableInstance instance = core.instance();
        List<SizedIngredient> requirements = instance == null ? null : instance.requirements(player.level().getRecipeManager());
        if (context == null || requirements == null || context.definition().assembler() == null) return Result.UNAVAILABLE;
        if (BuildableCosts.findLock(player, context.definition()).isPresent()) return Result.LOCKED;

        BuildableLedger ledger = instance.ledger();
        boolean added = false;
        if (!ledger.isComplete(requirements)) {
            if (player.isCreative()) ledger.addNextMissing(requirements);
            else if (!ledger.takeOneFrom(player.getInventory(), requirements)) return Result.NOTHING_TO_ADD;
            added = true;
            core.sync();
        }

        if (ledger.isComplete(requirements)) {
            if (context.definition().site().isMet(context.level(), context.controller())) {
                BuildableTransitions.assemble(core, requirements, player);
                return Result.COMPLETED;
            }
            if (!added) return Result.SITE_NOT_MET;
        }
        return Result.ADDED;
    }
}
