package com.resourceful_refinement.content.hessian_sack;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.Block;

public class HessianSackItem extends BlockItem {

    public HessianSackItem(Block block, Properties properties) {
        super(block, properties);
    }

    /** Keeps filled sacks out of other sacks, Shulker Boxes and Bundles. */
    @Override
    public boolean canFitInsideContainerItems() {
        return false;
    }
}
