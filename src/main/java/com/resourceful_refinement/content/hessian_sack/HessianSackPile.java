package com.resourceful_refinement.content.hessian_sack;

import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/** Picks which items to show at the top of a sack: more copies of fuller stacks, mixed together. */
final class HessianSackPile {
    static final int MAX_PER_STACK = 3;

    private HessianSackPile() {}

    /** Never more copies than there are items, so that a single tool shows up once. */
    static int copies(ItemStack stack) {
        if (stack.isEmpty()) return 0;
        return Math.min(stack.getCount(), Mth.positiveCeilDiv(MAX_PER_STACK * stack.getCount(), stack.getMaxStackSize()));
    }

    /** One entry per item to draw, from the bottom of the pile up, taking turns between the stacks. */
    static List<ItemStack> of(HessianSackBlockEntity sack) {
        List<ItemStack> pile = new ArrayList<>();
        for (int copy = 0; copy < MAX_PER_STACK; copy++) {
            for (int slot = 0; slot < sack.getContainerSize(); slot++) {
                ItemStack stack = sack.getItem(slot);
                if (copy < copies(stack)) pile.add(stack);
            }
        }
        return pile;
    }
}
