package com.resourceful_refinement.content.fracking_pump;

import com.resourceful_refinement.content.buildable.BuildableSite;
import com.resourceful_refinement.registry.ModBlocks;
import com.resourceful_refinement.registry.ModRecipeTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.state.BlockState;

/** A Fracking Pylon stands on a geyser, or on any other block that a loaded fracking recipe draws from. */
public class FrackingPumpSite implements BuildableSite {
    @Override
    public boolean isMet(LevelReader reader, BlockPos controller) {
        BlockState below = reader.getBlockState(controller.below());
        if (below.is(ModBlocks.GEYSER.get())) return true;
        // A recipe naming a block that doesn't exist reports air
        if (below.isAir() || !(reader instanceof Level level)) return false;
        return level.getRecipeManager().getAllRecipesFor(ModRecipeTypes.FRACKING_PUMP_TYPE.get()).stream()
                .anyMatch(recipe -> below.is(recipe.value().getSourceBlock()));
    }

    @Override
    public Component requirement() {
        return Component.translatable("buildable.resourceful_refinement.site.geyser");
    }
}
