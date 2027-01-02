package com.resourceful_refinement.content.block_assembly.recipe;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.level.block.state.BlockState;

public record BlockAssemblyInput(BlockState state) implements RecipeInput {
    @Override
    public ItemStack getItem(int slot) {
        return new ItemStack(state.getBlock());
    }

    @Override
    public int size() {
        return 1;
    }

    @Override
    public boolean isEmpty() {
        return state.isAir();
    }
}
