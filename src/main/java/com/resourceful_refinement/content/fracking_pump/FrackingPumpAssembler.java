package com.resourceful_refinement.content.fracking_pump;

import com.resourceful_refinement.content.buildable.BuildAxis;
import com.resourceful_refinement.content.buildable.BuildableContext;
import com.resourceful_refinement.content.buildable.assembly.BuildableAssembler;
import com.resourceful_refinement.content.buildable.assembly.MachineRemains;
import com.resourceful_refinement.content.buildable.layout.BuildableCell;
import com.resourceful_refinement.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class FrackingPumpAssembler implements BuildableAssembler {
    @Override
    public BlockState controllerState(BuildableContext context) {
        return ModBlocks.FRACKING_PUMP_OUTLET.get().defaultBlockState().setValue(FrackingPumpOutletBlock.FACING, context.front());
    }

    @Override
    public BlockState proxyState(BuildableContext context, BuildableCell cell) {
        return ModBlocks.FRACKING_PUMP_PROXY.get().defaultBlockState();
    }

    @Override
    public void bindProxy(BuildableContext context, BuildableCell cell, BlockEntity blockEntity) {
        BlockPos offset = blockEntity.getBlockPos().subtract(context.controller());
        if (blockEntity instanceof FrackingPumpProxyBlockEntity proxy) {
            proxy.setControllerData(context.controller(), offset.getX(), offset.getY(), offset.getZ());
        }
    }

    @Override
    public void onAssembled(BuildableContext context, BlockEntity controller, CompoundTag remains) {
        FrackingPumpOutletBlockEntity outlet = (FrackingPumpOutletBlockEntity) controller;
        outlet.restoreRemains(remains);
        outlet.activate(context.size().get(BuildAxis.HEIGHT));
    }

    @Override
    public MachineRemains dismantle(BuildableContext context, BlockEntity controller) {
        return ((FrackingPumpOutletBlockEntity) controller).shutDown();
    }
}
