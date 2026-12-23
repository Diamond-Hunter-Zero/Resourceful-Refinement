package com.resourceful_refinement.content.refinery;

import com.resourceful_refinement.content.buildable.BuildAxis;
import com.resourceful_refinement.content.buildable.BuildableContext;
import com.resourceful_refinement.content.buildable.assembly.BuildableAssembler;
import com.resourceful_refinement.content.buildable.assembly.MachineRemains;
import com.resourceful_refinement.content.buildable.layout.BuildableCell;
import com.resourceful_refinement.content.buildable.layout.CellKind;
import com.resourceful_refinement.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

public class RefineryAssembler implements BuildableAssembler {
    @Override
    public BlockState controllerState(BuildableContext context) {
        return ModBlocks.REFINERY_ACCESS_PORT.get().defaultBlockState()
                .setValue(RefineryAccessPortBlock.FACING, context.front())
                .setValue(RefineryAccessPortBlock.ASSEMBLED, true);
    }

    @Override
    public BlockState proxyState(BuildableContext context, BuildableCell cell) {
        return (cell.kind() == CellKind.KINETIC ? ModBlocks.REFINERY_KINETIC_PROXY : ModBlocks.REFINERY_PROXY).get().defaultBlockState();
    }

    /** Refinery proxies count their offsets from the front, exactly as cells do. */
    @Override
    public void bindProxy(BuildableContext context, BuildableCell cell, BlockEntity blockEntity) {
        Vec3i offset = cell.offset();
        if (blockEntity instanceof RefineryProxyBlockEntity proxy) {
            proxy.setControllerData(context.controller(), offset.getX(), offset.getY(), offset.getZ());
        } else if (blockEntity instanceof RefineryKineticProxyBlockEntity proxy) {
            proxy.setControllerData(context.controller(), offset.getX(), offset.getY(), offset.getZ());
        }
    }

    @Override
    public void onAssembled(BuildableContext context, BlockEntity controller, CompoundTag remains) {
        List<BlockPos> proxies = context.solidCells().stream().filter(cell -> cell.kind() != CellKind.CONTROLLER).map(context::worldPos).toList();
        RefineryAccessPortBlockEntity refinery = (RefineryAccessPortBlockEntity) controller;
        refinery.onAssembled(context.size().get(BuildAxis.HEIGHT) + RefineryAccessPortBlockEntity.FIXED_LAYERS, proxies);
        refinery.restoreRemains(remains);
    }

    @Override
    public MachineRemains dismantle(BuildableContext context, BlockEntity controller) {
        return ((RefineryAccessPortBlockEntity) controller).shutDown();
    }
}
