package com.resourceful_refinement.content.stuffing;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;

/**
 * Stuffing never exists in the world as a liquid: a source block becomes white wool as soon as it is placed.
 * Every way of placing a source (bucket, dispenser, open pipe, hose pulley, command) runs through {@link #onPlace}.
 */
public class StuffingBlock extends LiquidBlock {

    public StuffingBlock(FlowingFluid fluid, Properties properties) {
        super(fluid, properties);
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        if (state.getFluidState().isSource()) {
            level.setBlock(pos, Blocks.WHITE_WOOL.defaultBlockState(), Block.UPDATE_ALL);
            return;
        }
        super.onPlace(state, level, pos, oldState, movedByPiston);
    }
}
